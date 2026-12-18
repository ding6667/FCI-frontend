import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import { login as apiLogin, logout as apiLogout, me as apiMe } from '@/api/auth'
import { listSkus } from '@/api/biz/art'
import { listMembers } from '@/api/biz/crm'
import { listOrders } from '@/api/biz/oms'
import { listBatches, listInventory } from '@/api/biz/stk'
import { IS_API_MODE } from '@/api/env'
import { toApiError } from '@/api/http'
import { clearTokens, hasSession } from '@/api/token'
import { BATCHES, INVENTORY, MEMBERS, ORDERS } from '@/data/mock'
import { deriveBizId, submitBizApproval } from '@/lib/approvalFlow'
import { calcTotals, lineBase, lineNet, productById } from '@/lib/pricing'
import { levelOf } from '@/lib/pricing'
import { maskPhone, nowHM, pad4, round2 } from '@/lib/format'
import { useAdminStore } from '@/store/useAdminStore'
import type {
  Batch,
  BatchStatus,
  ExpiryLog,
  HeldTicket,
  InventoryRow,
  Member,
  ModalState,
  Order,
  PayMethod,
  Receipt,
  TicketLine,
} from '@/types'

/** 中性占位：真实身份一律来自 /auth/me，未登录时不得显示任何具体人名 */
const EMPLOYEE = { id: '', name: '', code: '', role: '', initial: '' }
const STORE_NAME = '望江路店 · A01'

/** 登录态持久化键：门店共用终端只落 sessionStorage */
const SESSION_KEY = 'fci:session'

/**
 * S4 折价 / S6 报损提交后，把审批单同步进管理台，
 * 否则刚提交的单子要刷新才在「审批中心」出现，演示时会显得断链。
 * 真实模式下管理台会以服务端列表为准（refresh 覆盖），这里只做即时插入。
 */
function pushAdminApproval(input: {
  approvalNo: string
  bizType: 'PRICE' | 'WASTE'
  bizId: string
  bizNo: string
  applyEmpId: string
  applyEmpName: string
  applyAmount: number
  passed: boolean
  auto: boolean
  snapshot: Record<string, unknown>
}) {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const createTime = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
  useAdminStore().recordApproval({
    id: input.approvalNo,
    approvalNo: input.approvalNo,
    bizType: input.bizType,
    bizId: input.bizId,
    bizNo: input.bizNo,
    applyEmpId: input.applyEmpId,
    applyEmpName: input.applyEmpName,
    applyAmount: input.applyAmount,
    needLevel: input.auto ? 1 : 2,
    approverEmpId: null,
    approverEmpName: null,
    approveResult: input.passed ? 1 : 0,
    approveTime: input.passed ? createTime : null,
    approveRemark: input.auto ? '额度内自动通过' : null,
    snapshotJson: JSON.stringify(input.snapshot),
    createTime,
  })
}

export interface LoginResult {
  ok: boolean
  field?: 'id' | 'pwd' | 'form'
  message?: string
  /** 业务错误码：AUTH_001 账号或口令错误、AUTH_003 冻结/锁定（需倒计时） */
  code?: string
}

/**
 * 演示模式下的权限全集（C-SEED@1 的 19 个权限点）。
 * 真实模式一律以 /auth/me 返回的 permissions 为准，禁止把权限码硬编码到页面。
 */
const DEMO_PERMISSIONS = [
  'employee:list',
  'employee:add',
  'employee:edit',
  'employee:leave',
  'employee:reset',
  'employee:grant',
  'employee:quota',
  'role:list',
  'role:add',
  'role:edit',
  'role:del',
  'role:grant',
  'perm:list',
  'approval:list',
  'approval:submit',
  'approval:decide',
  'audit:read',
  'art:price:change',
  'stk:waste:record',
]

export interface ToastState {
  message: string
  error: boolean
  visible: boolean
}

const PAY_NAME: Record<PayMethod, string> = {
  wechat: '微信支付',
  alipay: '支付宝',
  cash: '现金',
  balance: '会员余额',
}

/** 把 /auth/me 的结果映射成登录态切片 */
function profileState(profile: {
  empId?: string
  empName: string
  empNo: string
  jobTitle?: string | null
  storeId?: string | null
  storeName?: string | null
  permissions?: string[]
  approvalLimit?: number
}) {
  return {
    loggedIn: true,
    employee: {
      id: String(profile.empId ?? ''),
      name: profile.empName,
      code: profile.empNo,
      role: profile.jobTitle ?? '员工',
      initial: profile.empName.slice(0, 1),
    },
    storeId: String(profile.storeId ?? '') || '1',
    storeName: profile.storeName ?? STORE_NAME,
    permissions: profile.permissions ?? [],
    approvalLimit: Number(profile.approvalLimit ?? 0),
  }
}

interface PersistedSession {
  loggedIn?: boolean
  employee?: typeof EMPLOYEE
  storeId?: string
  storeName?: string
  permissions?: string[]
  approvalLimit?: number
}

function loadSession(): PersistedSession | null {
  try {
    const raw = sessionStorage.getItem(SESSION_KEY)
    if (!raw) return null
    return JSON.parse(raw) as PersistedSession
  } catch {
    return null
  }
}

/* ---------------- 只读业务数据 → 前端模型映射 ---------------- */

type ApiRecord = Record<string, unknown>

/** 后端 PageResult / 裸数组等统一取记录数组 */
function asRecordList(value: unknown): ApiRecord[] {
  if (Array.isArray(value)) return value as ApiRecord[]
  if (value && typeof value === 'object') {
    const rec = value as ApiRecord
    for (const key of ['records', 'list', 'rows', 'content']) {
      if (Array.isArray(rec[key])) return rec[key] as ApiRecord[]
    }
  }
  return []
}

function numOf(value: unknown, fallback = 0): number {
  const n = typeof value === 'number' ? value : Number(value)
  return Number.isFinite(n) ? n : fallback
}

function strOf(value: unknown, fallback = ''): string {
  return value === null || value === undefined || value === '' ? fallback : String(value)
}

const MEMBER_LEVELS = ['NORMAL', 'SILVER', 'GOLD', 'PLATINUM']

function toLevel(value: unknown): Member['level'] {
  const code = strOf(value).toUpperCase()
  return (MEMBER_LEVELS.includes(code) ? code : 'NORMAL') as Member['level']
}

/** yyyy-MM-dd */
function formatDate(value: unknown): string {
  const s = strOf(value)
  return s ? s.slice(0, 10).replace('T', ' ') : ''
}

/** HH:mm */
function formatHM(value: unknown): string {
  const m = strOf(value).match(/(\d{2}:\d{2})/)
  return m ? m[1] : ''
}

/** yyyy-MM-dd HH:mm */
function formatDateTime(value: unknown): string {
  const s = strOf(value)
  return s ? s.replace('T', ' ').slice(0, 16) : '—'
}

/** MemberVO → Member，缺失字段给默认值 */
function mapMemberVo(vo: ApiRecord): Member {
  const phone = strOf(vo.phone)
  return {
    id: strOf(vo.id),
    name: strOf(vo.nickname) || strOf(vo.realName) || '会员',
    phone,
    mask: phone ? maskPhone(phone) : '',
    level: toLevel(vo.levelCode),
    points: numOf(vo.pointsBalance),
    coupons: 0,
    growth: numOf(vo.growthValue),
    monthOrders: numOf(vo.orderCount),
    monthSpend: numOf(vo.totalAmount),
    tags: [],
    last: formatDateTime(vo.lastOrderTime),
    joined: formatDate(vo.registerTime),
  }
}

interface SkuLite {
  name: string
  price: number
  unit: string
}

/** 用 SKU 列表补全批次/库存缺失的商品名、售价、单位 */
function buildSkuMap(skusData: unknown): Map<string, SkuLite> {
  const map = new Map<string, SkuLite>()
  for (const vo of asRecordList(skusData)) {
    map.set(strOf(vo.id), {
      name: strOf(vo.productName),
      price: numOf(vo.price),
      unit: strOf(vo.saleUnit),
    })
  }
  return map
}

const BATCH_STATUS_MAP: Record<number, BatchStatus> = { 2: '已折价', 5: '已报损' }

/** BatchVO → Batch */
function mapBatchVo(vo: ApiRecord, skus: Map<string, SkuLite>): Batch {
  const sku = skus.get(strOf(vo.skuId))
  return {
    id: strOf(vo.id),
    batchId: strOf(vo.id),
    skuId: strOf(vo.skuId),
    batch: strOf(vo.batchNo),
    name: sku?.name || `批次 ${strOf(vo.batchNo)}`,
    icon: 'apple',
    remain: numOf(vo.remainingDays),
    stock: numOf(vo.availableQty),
    unit: sku?.unit || '件',
    price: sku?.price ?? numOf(vo.costPrice),
    cost: numOf(vo.costPrice),
    suggest: numOf(vo.nearExpiryFlag) === 1 ? '临期 · 建议折价' : '正常销售',
    status: BATCH_STATUS_MAP[numOf(vo.status)] ?? '待处置',
  }
}

/** InventoryVO → InventoryRow */
function mapInventoryVo(vo: ApiRecord, skus: Map<string, SkuLite>): InventoryRow {
  const sku = skus.get(strOf(vo.skuId))
  return {
    id: strOf(vo.id),
    skuId: strOf(vo.skuId),
    storeId: strOf(vo.storeId),
    name: sku?.name || `SKU ${strOf(vo.skuId)}`,
    batch: '',
    icon: 'apple',
    onHand: numOf(vo.availableQty),
    locked: numOf(vo.frozenQty),
    safety: numOf(vo.safetyQty),
    unit: sku?.unit || '件',
    status: numOf(vo.warnFlag) === 1 ? '需补货' : '正常',
    channel: { mp: 0, mt: 0, ele: 0 },
    sync: '已同步',
    transit: numOf(vo.inTransitQty),
  }
}

const ORDER_CHANNEL_MAP: Record<number, string> = { 1: '门店', 2: '小程序', 3: '美团', 4: '饿了么', 5: '抖音' }
const ORDER_STATUS_MAP: Record<number, Order['status']> = {
  2: '待拣货',
  3: '待拣货',
  4: '配送中',
  5: '待打包',
  6: '已完成',
}
const ORDER_FULFILL_MAP: Record<number, string> = { 1: '即时配送', 2: '到店自提', 3: '店内消费' }

function mapOrderItemVo(vo: ApiRecord): Order['items'][number] {
  return {
    skuId: strOf(vo.skuId),
    batchId: strOf(vo.batchId) || undefined,
    name: strOf(vo.productNameSnap) || '未知商品',
    icon: 'apple',
    qty: numOf(vo.qty),
    batch: strOf(vo.batchId),
    loc: '',
    loose: numOf(vo.weighType) === 1,
    est: vo.estNetWeight === undefined || vo.estNetWeight === null ? undefined : numOf(vo.estNetWeight),
    weight: vo.netWeight === undefined || vo.netWeight === null ? undefined : numOf(vo.netWeight),
  }
}

/** OrderVO → Order */
function mapOrderVo(vo: ApiRecord): Order {
  return {
    orderId: strOf(vo.id),
    storeId: strOf(vo.storeId),
    memberId: strOf(vo.memberId) || undefined,
    no: strOf(vo.orderNo),
    channel: ORDER_CHANNEL_MAP[numOf(vo.channel)] ?? '门店',
    status: ORDER_STATUS_MAP[numOf(vo.status)] ?? '待拣货',
    customer: strOf(vo.receiverName) || '散客',
    memberLevel: '普通',
    time: formatHM(vo.createTime),
    promise: formatHM(vo.promiseArriveTime),
    amount: numOf(vo.receivableAmount) || numOf(vo.receivedAmount),
    fulfillment: ORDER_FULFILL_MAP[numOf(vo.orderType)] ?? '即时配送',
    items: asRecordList(vo.items).map(mapOrderItemVo),
  }
}

let toastTimer: number | undefined

export const useAppStore = defineStore('app', () => {
  const saved = loadSession()

  /* ---------------- 登录态 ---------------- */
  const loggedIn = ref(saved?.loggedIn ?? false)
  const employee = ref<typeof EMPLOYEE>(saved?.employee ?? { ...EMPLOYEE })
  const storeName = ref(saved?.storeName ?? STORE_NAME)
  /** 当前门店主键：写操作统一从此取 storeId，缺省 '1' 以兼容演示数据 */
  const currentStoreId = ref<string>(saved?.storeId ?? '1')
  const permissions = ref<string[]>(saved?.permissions ?? (IS_API_MODE ? [] : DEMO_PERMISSIONS))
  const approvalLimit = ref<number>(saved?.approvalLimit ?? (IS_API_MODE ? 0 : 5000))

  const applyProfile = (profile: Parameters<typeof profileState>[0]) => {
    const st = profileState(profile)
    loggedIn.value = st.loggedIn
    employee.value = st.employee
    currentStoreId.value = st.storeId
    storeName.value = st.storeName
    permissions.value = st.permissions
    approvalLimit.value = st.approvalLimit
  }

  const loginAsync = async (id: string, pwd: string): Promise<LoginResult> => {
    const account = id.trim()
    if (!account) return { ok: false, field: 'id', message: '请输入工号或手机号' }
    if (!pwd) return { ok: false, field: 'pwd', message: '请输入登录密码' }

    if (!IS_API_MODE) {
      if (account !== '1001' && account !== '13800132046') {
        return { ok: false, field: 'form', message: '未找到该员工账号，请联系门店管理员' }
      }
      if (pwd !== '123456') {
        return { ok: false, field: 'pwd', message: '密码错误，请重试（演示密码 123456）' }
      }
      loggedIn.value = true
      permissions.value = DEMO_PERMISSIONS
      approvalLimit.value = 5000
      return { ok: true }
    }

    try {
      const profile = await apiLogin(account, pwd)
      applyProfile(profile)
      return { ok: true }
    } catch (error) {
      const apiError = toApiError(error)
      return { ok: false, field: 'form', message: apiError.message, code: apiError.code }
    }
  }

  const signOut = () => {
    if (IS_API_MODE) {
      void apiLogout().catch(() => clearTokens())
    }
    loggedIn.value = false
    // 退出后清空身份，避免登录页或下一班次残留上一个人的姓名
    employee.value = { ...EMPLOYEE }
    modal.value = null
    permissions.value = IS_API_MODE ? [] : DEMO_PERMISSIONS
    approvalLimit.value = 0
  }

  const restoreSession = async () => {
    if (!IS_API_MODE) return
    if (!hasSession()) {
      loggedIn.value = false
      return
    }
    try {
      const profile = await apiMe()
      applyProfile(profile)
    } catch {
      clearTokens()
      loggedIn.value = false
      permissions.value = []
    }
  }

  const can = (code: string) => !IS_API_MODE || permissions.value.includes(code)

  /* ---------------- 全局 UI ---------------- */
  const offline = ref(false)
  const queued = ref(0)
  const toggleOffline = () => {
    if (offline.value && queued.value > 0) {
      const n = queued.value
      offline.value = false
      queued.value = 0
      showToast(`网络已恢复，${n} 笔离线交易已补传成功`)
    } else {
      const prev = offline.value
      offline.value = !offline.value
      showToast(prev ? '已恢复在线模式' : '已切换离线模式：仅支持现金收款，交易本地暂存')
    }
    if (!offline.value && posPay.value !== 'cash') posPay.value = 'cash'
  }

  const toast = ref<ToastState>({ message: '', error: false, visible: false })
  const showToast = (message: string, error = false) => {
    toast.value = { message, error, visible: true }
    window.clearTimeout(toastTimer)
    toastTimer = window.setTimeout(() => {
      toast.value = { ...toast.value, visible: false }
    }, 2400)
  }
  const hideToast = () => {
    toast.value = { ...toast.value, visible: false }
  }

  const modal = ref<ModalState | null>(null)
  const openModal = (next: ModalState) => {
    modal.value = next
  }
  const closeModal = () => {
    modal.value = null
  }

  /* ---------------- 业务数据 ---------------- */
  const members = ref<Member[]>(MEMBERS.map((m) => ({ ...m })))
  const batches = ref<Batch[]>(BATCHES.map((b) => ({ ...b })))
  const orders = ref<Order[]>(ORDERS.map((o) => ({ ...o, items: o.items.map((i) => ({ ...i })) })))
  const inventory = ref<InventoryRow[]>(INVENTORY.map((i) => ({ ...i })))
  const expiryLogs = ref<ExpiryLog[]>([
    { time: '09:58', title: 'B20261028-03 已加入今日处置清单', by: '效期扫描 · 系统' },
    { time: '07:46', title: 'B20261024-02 已报损 2 盒，损耗 ¥86.40', by: '效期扫描 · 系统' },
  ])
  const addExpiryLog = (title: string, by?: string) => {
    expiryLogs.value = [
      { time: nowHM(), title, by: by ?? `${employee.value.name || '店员'} · ${employee.value.role || '员工'}` },
      ...expiryLogs.value,
    ].slice(0, 12)
  }

  const bizLoading = ref(false)

  /**
   * 真实模式下拉取只读业务数据（会员/商品/库存/批次/订单）。
   * 任一接口失败仅告警并保留对应演示数据，整体不阻断；返回失败域列表供页面提示。
   */
  const refreshBizData = async (): Promise<{ ok: boolean; failed: string[] }> => {
    if (!IS_API_MODE) return { ok: true, failed: [] }
    bizLoading.value = true
    const failed: string[] = []

    const settle = async (label: string, task: () => Promise<unknown>): Promise<unknown> => {
      try {
        return await task()
      } catch (error) {
        failed.push(label)
        console.warn(`[refreshBizData] ${label} 加载失败，保留演示数据：${toApiError(error).message}`)
        return undefined
      }
    }

    try {
      const [membersData, skusData, inventoryData, batchesData, ordersData] = await Promise.all([
        settle('会员', () => listMembers({ current: 1, size: 200 })),
        settle('商品', () => listSkus({ pageNo: 1, pageSize: 500 })),
        settle('库存', () => listInventory()),
        settle('批次', () => listBatches()),
        settle('订单', () => listOrders({ page: 1, size: 200 })),
      ])

      const skus = buildSkuMap(skusData)
      if (membersData !== undefined) members.value = asRecordList(membersData).map(mapMemberVo)
      if (inventoryData !== undefined) inventory.value = asRecordList(inventoryData).map((vo) => mapInventoryVo(vo, skus))
      if (batchesData !== undefined) batches.value = asRecordList(batchesData).map((vo) => mapBatchVo(vo, skus))
      if (ordersData !== undefined) orders.value = asRecordList(ordersData).map(mapOrderVo)
    } finally {
      bizLoading.value = false
    }

    return { ok: failed.length === 0, failed }
  }

  /* ---------------- 收银台 ---------------- */
  /** 购物行商品对应的后端 SKU 主键：按商品名回查库存映射（缺失为空，提交时由后端兜底） */
  const skuIdOfPid = (pid: string): string => {
    const p = productById(pid)
    if (!p) return ''
    return inventory.value.find((row) => row.name === p.name)?.skuId ?? ''
  }
  const posLines = ref<TicketLine[]>([
    { uid: 1, pid: 'apple', skuId: skuIdOfPid('apple'), qty: 1, weight: 1.24 },
    { uid: 2, pid: 'strawberry', skuId: skuIdOfPid('strawberry'), qty: 1 },
    { uid: 3, pid: 'cut', skuId: skuIdOfPid('cut'), qty: 1 },
  ])
  const posMemberId = ref<string | null>('m1')
  const posCouponId = ref<string | null>('pos1')
  const posPay = ref<PayMethod>('wechat')
  const posCategory = ref('全部')
  const posSearch = ref('')
  const currentLoose = ref('apple')
  const uidSeq = ref(4)
  const ticketSeq = ref(187)
  const held = ref<HeldTicket | null>(null)
  const lastReceipt = ref<Receipt | null>(null)

  const setPosCategory = (cat: string) => {
    posCategory.value = cat
  }
  const setPosSearch = (kw: string) => {
    posSearch.value = kw.trim().toLowerCase()
  }
  const setCurrentLoose = (pid: string) => {
    const p = productById(pid)
    if (!p?.loose) return
    currentLoose.value = pid
  }
  const addLine = (pid: string, qty = 1) => {
    const p = productById(pid)
    if (!p) return
    if (p.loose) {
      currentLoose.value = pid
      return
    }
    const existing = posLines.value.find((l) => l.pid === pid && !productById(l.pid)?.loose)
    if (existing) {
      posLines.value = posLines.value.map((l) =>
        l.uid === existing.uid ? { ...l, qty: Math.min(9, l.qty + qty) } : l,
      )
      return
    }
    posLines.value = [...posLines.value, { uid: uidSeq.value, pid, skuId: skuIdOfPid(pid), qty }]
    uidSeq.value += 1
  }
  const addWeighLine = (net: number) => {
    const p = productById(currentLoose.value)
    if (!p) return
    posLines.value = [...posLines.value, { uid: uidSeq.value, pid: p.id, skuId: skuIdOfPid(p.id), qty: 1, weight: net }]
    uidSeq.value += 1
    showToast(`${p.name} ${net.toFixed(3)}kg 已加入清单`)
  }
  const changeLineQty = (uid: number, delta: number) => {
    posLines.value = posLines.value.map((l) => {
      if (l.uid !== uid) return l
      const p = productById(l.pid)
      if (!p || p.loose) return l
      return { ...l, qty: Math.max(1, Math.min(9, l.qty + delta)) }
    })
  }
  const removeLine = (uid: number) => {
    posLines.value = posLines.value.filter((l) => l.uid !== uid)
    showToast('已从清单移除')
  }
  const applyExpiryDiscount = () => {
    let count = 0
    posLines.value = posLines.value.map((l) => {
      const p = productById(l.pid)
      if (p?.nearExpiry && !l.discounted) {
        count += 1
        return { ...l, discounted: true }
      }
      return l
    })
    showToast(`已应用临期 7 折：${count} 行 · 会员价不叠加`)
  }
  const chooseMember = (id: string | null) => {
    const member = id ? members.value.find((m) => m.id === id) ?? null : null
    posMemberId.value = member?.id ?? null
    closeModal()
    showToast(member ? `已识别会员：${member.name} · ${levelOf(member).short}` : '已按散客结算')
  }
  const chooseCoupon = (id: string | null) => {
    posCouponId.value = id
    closeModal()
    showToast(id ? '优惠券已应用，实收金额已重算' : '已取消使用优惠券')
  }
  const setPay = (method: PayMethod) => {
    if (method === 'balance') {
      showToast('会员储值功能本期未开通', true)
      return
    }
    if (offline.value && method !== 'cash') {
      showToast('离线模式仅支持现金收款', true)
      return
    }
    posPay.value = method
  }
  const holdTicket = () => {
    if (!posLines.value.length) {
      showToast('购物单为空，无法挂单', true)
      return
    }
    if (held.value) {
      showToast('已有一笔挂单，请先取单', true)
      return
    }
    held.value = {
      lines: posLines.value.map((l) => ({ ...l })),
      memberId: posMemberId.value,
      couponId: posCouponId.value,
    }
    posLines.value = []
    posMemberId.value = null
    posCouponId.value = null
    showToast('已挂单 1 笔，购物单已清空')
  }
  const restoreTicket = () => {
    if (!held.value) return
    posLines.value = held.value.lines.map((l) => ({ ...l }))
    posMemberId.value = held.value.memberId
    posCouponId.value = held.value.couponId
    held.value = null
    showToast('已取回挂单')
  }
  const clearTicket = () => {
    posLines.value = []
    posMemberId.value = null
    posCouponId.value = null
    closeModal()
    showToast('购物单已清空')
  }
  const finalizeSale = (method: PayMethod, received = 0) => {
    if (!posLines.value.length) {
      showToast('购物单为空', true)
      return
    }
    const member = posMemberId.value
      ? members.value.find((m) => m.id === posMemberId.value) ?? null
      : null
    const totals = calcTotals(posLines.value, member, posCouponId.value)
    const seq = ticketSeq.value
    const slip = `A01-${pad4(seq)}`
    const now = new Date()
    const trade = `T${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, '0')}${String(now.getDate()).padStart(2, '0')}${pad4(seq)}`

    const items = posLines.value.map((l) => {
      const p = productById(l.pid)
      if (!p) return { name: '未知商品', meta: '', amount: 0, discounted: false }
      const meta = p.loose
        ? `${Number(l.weight).toFixed(3)}kg × ¥${p.price.toFixed(2)}/500g`
        : `× ${l.qty} · ${p.batch}`
      return { name: p.name, meta, amount: lineNet(l), discounted: !!(p.nearExpiry && l.discounted) }
    })

    const change = method === 'cash' ? Math.max(0, round2(received - totals.payable)) : 0
    const receipt: Receipt = {
      slip,
      trade,
      time: nowHM(),
      member: member ? { ...member } : null,
      items,
      base: totals.base,
      memberSaving: totals.memberSaving,
      expirySaving: totals.expirySaving,
      coupon: totals.couponOK && totals.coupon ? totals.coupon : null,
      couponAmount: totals.couponAmount,
      payable: totals.payable,
      payName: PAY_NAME[method],
      received: method === 'cash' ? received : null,
      change,
      points: totals.points,
      offline: offline.value,
      seq,
    }

    ticketSeq.value = seq + 1
    lastReceipt.value = receipt
    if (offline.value) queued.value = queued.value + 1
    if (member) {
      members.value = members.value.map((m) =>
        m.id === member.id
          ? {
              ...m,
              points: m.points + totals.points,
              coupons: totals.couponOK ? Math.max(0, m.coupons - 1) : m.coupons,
            }
          : m,
      )
    }
    modal.value = { type: 'receipt', receipt }
  }
  const nextSale = () => {
    posLines.value = []
    posMemberId.value = null
    posCouponId.value = null
    posPay.value = offline.value ? 'cash' : 'wechat'
    modal.value = null
    showToast('已开启新销售单')
  }

  /* ---------------- 筛选条件 ---------------- */
  const expiryFilter = ref('全部')
  const orderChannel = ref('全部')
  const inventoryFilter = ref('全部')
  const memberFilter = ref('全部')
  const setExpiryFilter = (f: string) => {
    expiryFilter.value = f
  }
  const setOrderChannel = (c: string) => {
    orderChannel.value = c
  }
  const setInventoryFilter = (f: string) => {
    inventoryFilter.value = f
  }
  const setMemberFilter = (f: string) => {
    memberFilter.value = f
  }

  /* ---------------- 领域动作 ---------------- */
  const applyBatchDiscount = async (id: string, rate: number) => {
    const b = batches.value.find((x) => x.id === id)
    if (!b) return
    const newPrice = round2(b.price * rate)
    const below = newPrice < b.cost
    const rateText = `${Math.round(rate * 10)} 折`

    // 高于成本保护线：直接生效，不需要审批
    if (!below) {
      batches.value = batches.value.map((x) =>
        x.id === id ? { ...x, newPrice, appliedRate: rate, status: '已折价' as BatchStatus } : x,
      )
      addExpiryLog(`${b.name} ${b.batch} 已折价（${rateText}），新价 ¥${newPrice.toFixed(2)}`)
      closeModal()
      showToast(`已折价：${b.name} 新价 ¥${newPrice.toFixed(2)}`)
      return
    }

    // 低于成本线：提交 PRICE 审批；让利额在额度内会自动通过（§4.5 #19）
    const amount = round2((b.price - newPrice) * b.stock)
    const bizId = deriveBizId(b.batch)
    const snapshot = {
      batchId: b.id,
      batchNo: b.batch,
      name: b.name,
      oldPrice: b.price,
      newPrice,
      rate,
      stock: b.stock,
      unit: b.unit,
      costLine: b.cost,
      discountAmount: amount,
    }
    try {
      const outcome = await submitBizApproval({
        bizType: 'PRICE',
        bizId,
        bizNo: b.batch,
        applyEmpId: employee.value.id,
        applyAmount: amount,
        limit: approvalLimit.value,
        snapshot,
      })
      pushAdminApproval({
        approvalNo: outcome.approvalNo,
        bizType: 'PRICE',
        bizId,
        bizNo: b.batch,
        applyEmpId: employee.value.id,
        applyEmpName: employee.value.name,
        applyAmount: amount,
        passed: outcome.passed,
        auto: outcome.auto,
        snapshot,
      })
      const status: BatchStatus = outcome.passed ? '已折价' : '审批中'
      batches.value = batches.value.map((x) => (x.id === id ? { ...x, newPrice, appliedRate: rate, status } : x))
      addExpiryLog(
        outcome.passed
          ? `${b.name} ${b.batch} 折价 ${rateText} 已通过审批（${outcome.approvalNo}），新价 ¥${newPrice.toFixed(2)}`
          : `${b.name} ${b.batch} 折价 ${rateText} 低于成本线，已提交审批（${outcome.approvalNo}）`,
      )
      closeModal()
      showToast(
        outcome.passed
          ? `审批已通过（${outcome.approvalNo}）：${b.name} 新价 ¥${newPrice.toFixed(2)}`
          : `已提交店长审批（${outcome.approvalNo}），审核通过后自动生效`,
      )
    } catch (error) {
      // 失败不关弹窗，保留用户输入便于重试（bizType+bizId 幂等，重提安全）
      showToast(toApiError(error).message, true)
    }
  }
  const applyBatchDisposition = async (
    id: string,
    type: 'cut' | 'waste',
    extra?: { reason?: string; remark?: string },
  ) => {
    const b = batches.value.find((x) => x.id === id)
    if (!b) return

    // 转果切：加工领料，不涉及金额审批
    if (type === 'cut') {
      batches.value = batches.value.map((x) => (x.id === id ? { ...x, status: '已转果切' } : x))
      addExpiryLog(`${b.name} ${b.batch} 已转果切，原料 ${b.stock} ${b.unit} 出库`)
      closeModal()
      showToast(`已转果切：${b.name}，加工领料单已生成`)
      return
    }

    // 报损：损耗金额走 WASTE 审批，通过后才落损耗台账
    const amount = round2(b.cost * b.stock)
    const bizId = deriveBizId(b.batch)
    const reason = extra?.reason ?? '品质下降 · 不可售'
    const snapshot = {
      batchId: b.id,
      batchNo: b.batch,
      name: b.name,
      qty: b.stock,
      unit: b.unit,
      cost: b.cost,
      lossAmount: amount,
      reason,
      remark: extra?.remark ?? '',
    }
    try {
      const outcome = await submitBizApproval({
        bizType: 'WASTE',
        bizId,
        bizNo: b.batch,
        applyEmpId: employee.value.id,
        applyAmount: amount,
        limit: approvalLimit.value,
        snapshot,
      })
      pushAdminApproval({
        approvalNo: outcome.approvalNo,
        bizType: 'WASTE',
        bizId,
        bizNo: b.batch,
        applyEmpId: employee.value.id,
        applyEmpName: employee.value.name,
        applyAmount: amount,
        passed: outcome.passed,
        auto: outcome.auto,
        snapshot,
      })
      const status: BatchStatus = outcome.passed ? '已报损' : '审批中'
      batches.value = batches.value.map((x) => (x.id === id ? { ...x, status } : x))
      addExpiryLog(
        outcome.passed
          ? `${b.name} ${b.batch} 已报损 ${b.stock} ${b.unit}（${reason}），损耗 ¥${amount.toFixed(2)}（${outcome.approvalNo}）`
          : `${b.name} ${b.batch} 报损 ¥${amount.toFixed(2)} 已提交审批（${outcome.approvalNo}）`,
      )
      closeModal()
      showToast(
        outcome.passed
          ? `已报损：${b.name}，损耗 ¥${amount.toFixed(2)} · 单号 ${outcome.approvalNo}`
          : `报损已提交审批（${outcome.approvalNo}），通过后扣减批次库存`,
      )
    } catch (error) {
      showToast(toApiError(error).message, true)
    }
  }
  const advanceOrder = (no: string) => {
    const o = orders.value.find((x) => x.no === no)
    if (!o) return
    if (o.status === '待打包') {
      orders.value = orders.value.map((x) => (x.no === no ? { ...x, status: '配送中' } : x))
      showToast(`${no} 已交接出库，骑手已接单`)
    } else if (o.status === '配送中') {
      orders.value = orders.value.map((x) => (x.no === no ? { ...x, status: '已完成' } : x))
      showToast(`${no} 已确认送达，顾客将收到评价邀请`)
    }
  }
  const confirmPick = (no: string, weights: number[]) => {
    const o = orders.value.find((x) => x.no === no)
    if (!o) return
    if (weights.some((w) => w <= 0)) {
      showToast('实称重量必须大于 0', true)
      return
    }
    let diff = 0
    const items = o.items.map((it, idx) => {
      if (!it.loose) return it
      const p = productById(it.name)
      const price = p?.price ?? 0
      const est = it.est ?? 0
      const v = weights[idx] ?? est
      diff += round2((v - est) * (price / 0.5))
      return { ...it, weight: v }
    })
    diff = round2(diff)
    orders.value = orders.value.map((x) =>
      x.no === no ? { ...x, items, amount: round2(x.amount + diff), status: '待打包' } : x,
    )
    closeModal()
    showToast(
      `拣货完成 · 已转待打包${Math.abs(diff) > 0.01 ? `，差额 ${diff > 0 ? '+' : ''}¥${diff.toFixed(2)}` : ''}`,
    )
  }
  const confirmReplenish = (id: string, qty: number) => {
    const i = inventory.value.find((x) => x.id === id)
    if (!i) return
    if (qty <= 0) {
      showToast('补货量必须大于 0', true)
      return
    }
    inventory.value = inventory.value.map((x) =>
      x.id === id ? { ...x, transit: x.transit + qty, sync: '待同步' } : x,
    )
    closeModal()
    showToast(`已提交补货 ${qty} ${i.unit}，预计明天 06:00 到店`)
  }
  const issueCoupon = (memberId: string, title: string) => {
    const m = members.value.find((x) => x.id === memberId)
    if (!m) return
    members.value = members.value.map((x) => (x.id === memberId ? { ...x, coupons: x.coupons + 1 } : x))
    modal.value = { type: 'memberDetail', id: memberId }
    showToast(`已向 ${m.name} 发放「${title}」，券包共 ${m.coupons + 1} 张`)
  }
  const registerMember = ({ phone, name }: { phone: string; name: string }): string | null => {
    if (members.value.some((m) => m.phone === phone)) return '该手机号已注册，请直接识别会员（MBR_002）'
    if (!name || name.length > 50) return '昵称需为 1–50 个字'
    const member: Member = {
      id: `m${Date.now()}`,
      name,
      phone,
      mask: maskPhone(phone),
      level: 'NORMAL',
      points: 0,
      coupons: 2,
      growth: 0,
      monthOrders: 0,
      monthSpend: 0,
      tags: ['新会员', '门店注册'],
      last: '刚刚',
      joined: new Date().toISOString().slice(0, 10),
    }
    members.value = [member, ...members.value]
    modal.value = null
    showToast(`会员注册成功：${name}，2 张新人券已入券包`)
    return null
  }

  // 登录态持久化：整对象同步到 sessionStorage，业务数据不落本地
  watch(
    [loggedIn, employee, storeName, currentStoreId, permissions, approvalLimit],
    () => {
      try {
        sessionStorage.setItem(
          SESSION_KEY,
          JSON.stringify({
            loggedIn: loggedIn.value,
            employee: employee.value,
            storeId: currentStoreId.value,
            storeName: storeName.value,
            permissions: permissions.value,
            approvalLimit: approvalLimit.value,
          }),
        )
      } catch {
        // sessionStorage 不可用时降级为纯内存态
      }
    },
    { deep: true },
  )

  return {
    /* 登录态 */
    loggedIn,
    employee,
    storeName,
    currentStoreId,
    permissions,
    approvalLimit,
    loginAsync,
    signOut,
    restoreSession,
    can,
    /* 全局 UI */
    offline,
    queued,
    toggleOffline,
    toast,
    showToast,
    hideToast,
    modal,
    openModal,
    closeModal,
    /* 业务数据 */
    members,
    batches,
    orders,
    inventory,
    bizLoading,
    refreshBizData,
    expiryLogs,
    addExpiryLog,
    /* 收银台 */
    posLines,
    posMemberId,
    posCouponId,
    posPay,
    posCategory,
    posSearch,
    currentLoose,
    uidSeq,
    ticketSeq,
    held,
    lastReceipt,
    setPosCategory,
    setPosSearch,
    setCurrentLoose,
    addLine,
    addWeighLine,
    changeLineQty,
    removeLine,
    applyExpiryDiscount,
    chooseMember,
    chooseCoupon,
    setPay,
    holdTicket,
    restoreTicket,
    clearTicket,
    finalizeSale,
    nextSale,
    /* 筛选条件 */
    expiryFilter,
    orderChannel,
    inventoryFilter,
    memberFilter,
    setExpiryFilter,
    setOrderChannel,
    setInventoryFilter,
    setMemberFilter,
    /* 领域动作 */
    applyBatchDiscount,
    applyBatchDisposition,
    advanceOrder,
    confirmPick,
    confirmReplenish,
    issueCoupon,
    registerMember,
  }
})

/** 供页面复用的派生计算：当前购物单小计 */
export const selectPosTotals = (s: ReturnType<typeof useAppStore>) => {
  const member = s.posMemberId ? s.members.find((m) => m.id === s.posMemberId) ?? null : null
  return calcTotals(s.posLines, member, s.posCouponId)
}

/** 行原价（用于临期折价提示） */
export { lineBase, lineNet }
