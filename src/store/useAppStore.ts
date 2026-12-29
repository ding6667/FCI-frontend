import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import { login as apiLogin, logout as apiLogout, me as apiMe } from '@/api/auth'
import { applyNearExpiryDiscount, calcPrice, listSkus } from '@/api/biz/art'
import {
  balanceRecords as apiBalanceRecords,
  changeMemberPoints,
  issueCoupon as apiIssueCoupon,
  listCouponTemplates,
  listMembers,
  listUsableCoupons,
  memberBalance as apiMemberBalance,
  rechargeBalance as apiRechargeBalance,
  registerMember as apiRegisterMember,
} from '@/api/biz/crm'
import {
  applyRefund,
  assessAfterSale,
  compensateAfterSale,
  createAfterSale,
  createOrder,
  dispatchDelivery,
  getAfterSale,
  getOrder,
  listAfterSales,
  listDeliveries,
  listOrders,
  listPickTasksByOrder,
  pickupDelivery,
  pickupVerify,
  signDelivery,
  startPickTask,
  submitPick,
} from '@/api/biz/oms'
import { createPayment, paymentCallback } from '@/api/biz/fin'
import { deductInventory, listBatches, listInventory, recordWaste, stopSale } from '@/api/biz/stk'
import { bizRequest } from '@/api/bizClient'
import { IS_API_MODE } from '@/api/env'
import { toApiError } from '@/api/http'
import { clearTokens, hasSession } from '@/api/token'
import { BATCHES, INVENTORY, MEMBERS, ORDERS, POS_COUPONS, PRODUCTS } from '@/data/mock'
import { deriveBizId, submitBizApproval } from '@/lib/approvalFlow'
import { calcTotals, levelOf, lineBase, lineNet, productById, setCouponCatalog, setProductCatalog } from '@/lib/pricing'
import { maskPhone, nowHM, pad4, round2 } from '@/lib/format'
import { useAdminStore } from '@/store/useAdminStore'
import type {
  AfterSale,
  Batch,
  BatchStatus,
  ExpiryLog,
  HeldTicket,
  InventoryRow,
  Member,
  ModalState,
  Order,
  PayMethod,
  PosCoupon,
  Product,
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

function asRecord(value: unknown): ApiRecord | null {
  return value && typeof value === 'object' ? (value as ApiRecord) : null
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

/* ---------------- 收银台真实商品/券映射 ---------------- */

const PRODUCT_ICONS = ['apple', 'strawberry', 'orange', 'grape', 'mango', 'pear', 'watermelon', 'blueberry', 'cherry', 'cut', 'durian', 'gift']

/** 商城商品（9001–9013）对应的水果插画键：主图加载失败时的兜底，也用于卡面底色 */
const SKU_ICON: Record<string, string> = {
  '9001': 'strawberry',
  '9002': 'cherry',
  '9003': 'mango',
  '9004': 'apple',
  '9005': 'orange',
  '9006': 'watermelon',
  '9007': 'grape',
  '9008': 'blueberry',
  '9009': 'cut',
  '9010': 'durian',
  '9011': 'pear',
  '9012': 'tomato',
  '9013': 'gift',
}

function pickProductIcon(skuId: string): string {
  if (SKU_ICON[skuId]) return SKU_ICON[skuId]
  const n = Number(skuId)
  const idx = Number.isFinite(n) ? Math.abs(n) : skuId.length
  return PRODUCT_ICONS[idx % PRODUCT_ICONS.length]
}

/** SkuVO + 库存行 → 收银台 Product（id 即后端 SKU 主键，供下单直取；image 为商品主图） */
function mapSkuToProduct(vo: ApiRecord, invBySku: Map<string, number>): Product {
  const skuId = strOf(vo.id)
  const loose = numOf(vo.weighType) === 1
  const unit = strOf(vo.saleUnit)
  const sellable = vo.sellable !== false
  const onHand = invBySku.get(skuId)
  const stockText =
    onHand === undefined
      ? sellable
        ? loose
          ? '称重'
          : '现货'
        : '缺货'
      : loose
        ? `${onHand.toFixed(1)}kg`
        : `${Math.round(onHand)} ${unit || '件'}`
  const categoryName = strOf(vo.categoryName)
  const image = strOf(vo.mainImageUrl)
  return {
    id: skuId,
    name: strOf(vo.productName) || `SKU ${skuId}`,
    cat: categoryName || (numOf(vo.categoryId) ? `分类${numOf(vo.categoryId)}` : '商品'),
    price: numOf(vo.price),
    loose,
    tare: numOf(vo.tareWeight),
    batch: strOf(vo.skuCode) || '在售',
    remain: numOf(vo.shelfLifeDays),
    stock: sellable ? stockText : '0 缺货',
    icon: pickProductIcon(skuId),
    image: image || undefined,
    pinyin: '',
    barcode: strOf(vo.barcode),
    nearExpiry: false,
  }
}

/** MemberCouponVO → 收银台 PosCoupon（discountAmount 已按订单金额由后端算好实扣额） */
function mapMemberCoupon(vo: ApiRecord): PosCoupon {
  const amount = numOf(vo.discountAmount)
  return {
    id: strOf(vo.id),
    title: strOf(vo.couponName) || '优惠券',
    amount: amount > 0 ? amount : undefined,
    threshold: numOf(vo.thresholdAmount),
    scope: '门店收银台 · 会员券',
  }
}

function nowDateTime(): string {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

const AFTER_SALE_TYPE: Record<number, string> = { 1: '退换货', 2: '退换货', 3: '坏果', 4: '短重', 5: '退换货', 6: '退换货', 7: '退换货' }
const AFTER_SALE_STATUS: Record<number, AfterSale['status']> = { 0: '待复检', 1: '待审批', 2: '待审批', 3: '已退款', 4: '已拒绝', 5: '已拒绝' }

/** AfterSaleTicketVO → AfterSale（订单号/会员名由本地订单与会员列表补全） */
function mapAfterSaleVo(vo: ApiRecord, orderNo: string, memberName: string, memberLevel: AfterSale['level']): AfterSale {
  const paid = numOf(vo.expectAmount)
  const amount = numOf(vo.approvedAmount) || numOf(vo.finalAmount)
  const typeCode = numOf(vo.type)
  return {
    id: strOf(vo.id),
    ticketId: strOf(vo.id),
    orderId: strOf(vo.orderId),
    memberId: strOf(vo.memberId) || undefined,
    batchId: strOf(vo.batchId) || undefined,
    no: strOf(vo.ticketNo),
    order: orderNo,
    member: memberName,
    level: memberLevel,
    channel: '到店当面',
    type: AFTER_SALE_TYPE[typeCode] ?? '退换货',
    paid,
    ratio: numOf(vo.issueRatio),
    amount,
    status: AFTER_SALE_STATUS[numOf(vo.status)] ?? '待复检',
    hours: 0,
    restock: '报损',
    time: formatDateTime(vo.createTime),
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
      // apiLogout 内部先读取 refreshToken 再请求，随后同步清本地令牌，避免整页跳转后又被 restoreSession 恢复
      void apiLogout().catch(() => {})
      clearTokens()
    }
    loggedIn.value = false
    // 退出后清空身份，避免登录页或下一班次残留上一个人的姓名
    employee.value = { ...EMPLOYEE }
    modal.value = null
    permissions.value = IS_API_MODE ? [] : DEMO_PERMISSIONS
    approvalLimit.value = 0
    // 退出登录必须回到登录页；SPA 内未清路由时仅清状态会停留在 /app
    if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
      window.location.replace('/login')
    }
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
  /** 收银台商品目录（api 模式由 /art/skus 加载，mock 模式为演示数据） */
  const products = ref<Product[]>(IS_API_MODE ? [] : PRODUCTS.map((p) => ({ ...p })))
  /** 当前会员可用券（api 模式由 /crm/coupons/usable 加载） */
  const coupons = ref<PosCoupon[]>(IS_API_MODE ? [] : POS_COUPONS.map((c) => ({ ...c })))
  setProductCatalog(products.value)
  setCouponCatalog(coupons.value)

  /** 售后工单（api 模式由 /oms/after-sales 加载） */
  const afterSales = ref<AfterSale[]>([])

  const reloadOrders = async () => {
    if (!IS_API_MODE) return
    try {
      const data = await listOrders({ page: 1, size: 200 })
      orders.value = asRecordList(data).map(mapOrderVo)
    } catch (error) {
      console.warn(`[reloadOrders] 订单刷新失败：${toApiError(error).message}`)
    }
  }

  const loadAfterSales = async () => {
    if (!IS_API_MODE) return
    try {
      const data = await listAfterSales({ storeId: Number(currentStoreId.value) || 1, page: 1, size: 200 })
      afterSales.value = asRecordList(data).map((vo) => {
        const ord = orders.value.find((o) => o.orderId === strOf(vo.orderId))
        const mem = members.value.find((m) => m.id === strOf(vo.memberId))
        return mapAfterSaleVo(vo, ord?.no ?? strOf(vo.orderId), mem?.name ?? '散客', mem?.level ?? 'NORMAL')
      })
    } catch (error) {
      console.warn(`[loadAfterSales] 售后工单加载失败：${toApiError(error).message}`)
    }
  }

  /** 受理售后：真实建单（AfterSaleCreateCmd），返回本地映射后的工单 */
  const createAfterSaleTicket = async (input: {
    order: string
    memberId: string
    type: string
    paid: number
    ratio: number
    hours: number
    restock: '回库' | '报损'
    proof?: boolean
  }): Promise<AfterSale> => {
    const order = orders.value.find((o) => o.no === input.order.trim())
    if (!order) throw new Error('未找到原订单，请核对订单号')
    const member = members.value.find((m) => m.id === input.memberId)
    const typeMap: Record<string, number> = { 退换货: 1, 坏果: 3, 短重: 4 }
    const ticketNo = strOf(
      await createAfterSale({
        orderId: Number(order.orderId),
        type: typeMap[input.type] ?? 1,
        sourceChannel: 2,
        applyReason: `${input.type} · 门店受理`,
        issueRatio: input.ratio,
        expectAmount: round2(input.paid * input.ratio),
        evidenceJson: input.proof ? '{"proof":true}' : '{}',
      }),
    )
    if (!ticketNo) throw new Error('受理失败：后端未返回工单号')
    const vo = asRecord(await getAfterSale(ticketNo))
    const mapped = mapAfterSaleVo(vo ?? {}, order.no, member?.name ?? '散客', member?.level ?? 'NORMAL')
    afterSales.value = [mapped, ...afterSales.value.filter((a) => a.id !== mapped.id)]
    return mapped
  }

  /** 复检并退款：核定 → 退款（oms /refunds），状态以服务端为准 */
  const processAfterSaleTicket = async (id: string): Promise<AfterSale | null> => {
    const current = afterSales.value.find((a) => a.id === id)
    if (!current) return null
    const vo = asRecord(await getAfterSale(current.no))
    const ticketId = numOf(vo?.id)
    if (!ticketId) throw new Error('售后工单不存在或已关闭')
    const assess = asRecord(await assessAfterSale(String(ticketId), { issueRatio: current.ratio || undefined }))
    const approved = numOf(assess?.approvedAmount) || current.amount
    await applyRefund({ ticketId, refundAmount: approved, refundChannel: 1 })
    await loadAfterSales()
    return afterSales.value.find((a) => a.id === id) ?? { ...current, status: '已退款', amount: approved }
  }

  /** 自提核销（订单 5-待自提→6-已完成） */
  const verifyPickupOrder = async (no: string, pickupCode: string) => {
    await pickupVerify(no, { pickupCode })
    await reloadOrders()
  }

  /** 会员储值余额/流水（T10） */
  const memberBalanceInfo = ref<Record<string, unknown> | null>(null)
  const memberBalanceRecords = ref<Record<string, unknown>[]>([])
  const loadMemberBalance = async (memberId: string) => {
    memberBalanceInfo.value = null
    if (!IS_API_MODE) return
    try {
      memberBalanceInfo.value = asRecord(await apiMemberBalance(Number(memberId)))
    } catch (error) {
      showToast(`储值余额查询失败：${toApiError(error).message}`, true)
    }
  }
  const loadMemberBalanceRecords = async (memberId: string) => {
    memberBalanceRecords.value = []
    if (!IS_API_MODE) return
    try {
      memberBalanceRecords.value = asRecordList(await apiBalanceRecords(Number(memberId), { current: 1, size: 50 }))
    } catch (error) {
      showToast(`储值流水加载失败：${toApiError(error).message}`, true)
    }
  }
  const rechargeMemberBalance = async (memberId: string, amount: number, giftAmount = 0, remark = '门店充值') => {
    if (!IS_API_MODE) {
      showToast('储值充值需真实后端（当前为演示模式，未落库）', true)
      return
    }
    if (!amount || amount <= 0) {
      showToast('充值金额必须大于 0', true)
      return
    }
    try {
      await apiRechargeBalance(Number(memberId), {
        amount,
        giftAmount,
        refNo: `RC${Date.now()}`,
        remark,
        operatorEmpId: Number(employee.value.id) || undefined,
      })
      showToast(`充值成功：本金 ¥${round2(amount)}${giftAmount ? ` + 赠送 ¥${round2(giftAmount)}` : ''}`)
      await loadMemberBalance(memberId)
      await loadMemberBalanceRecords(memberId)
    } catch (error) {
      showToast(`充值失败：${toApiError(error).message}`, true)
    }
  }

  /** 券模板列表（发券弹窗下拉直选模板 id） */
  const couponTemplates = ref<Array<{ id: string; name: string; discount: number; threshold: number }>>([])
  const loadCouponTemplates = async () => {
    if (!IS_API_MODE) {
      couponTemplates.value = []
      return
    }
    try {
      const data = await listCouponTemplates({ current: 1, size: 100, status: 1 })
      couponTemplates.value = asRecordList(data).map((vo) => ({
        id: strOf(vo.id),
        name: strOf(vo.couponName) || '优惠券',
        discount: numOf(vo.discountAmount),
        threshold: numOf(vo.thresholdAmount),
      }))
    } catch (error) {
      couponTemplates.value = []
      console.warn(`[loadCouponTemplates] 券模板加载失败：${toApiError(error).message}`)
    }
  }

  /** 按券模板 id 发券：POST /crm/coupons/{id}/issue */
  const issueCouponById = async (memberId: string, couponId: string, couponName?: string) => {
    const m = members.value.find((x) => x.id === memberId)
    if (!m) return
    if (!IS_API_MODE) {
      members.value = members.value.map((x) => (x.id === memberId ? { ...x, coupons: x.coupons + 1 } : x))
      modal.value = { type: 'memberDetail', id: memberId }
      showToast(`已向 ${m.name} 发放「${couponName || '优惠券'}」，券包共 ${m.coupons + 1} 张`)
      return
    }
    try {
      await apiIssueCoupon(String(couponId), { couponId: Number(couponId), memberIds: [Number(memberId)], channel: 'POS' })
      modal.value = { type: 'memberDetail', id: memberId }
      showToast(`已向 ${m.name} 发放「${couponName || '优惠券'}」`)
    } catch (error) {
      showToast(toApiError(error).message, true)
    }
  }

  /** 创建赔付单：POST /oms/compensations（CompensationCreateCmd） */
  const createCompensation = async (ticketId: string, compAmount: number, reasonCode = 'BAD_FRUIT') => {
    if (!ticketId) {
      showToast('工单缺少主键，无法创建赔付单', true)
      return
    }
    if (!IS_API_MODE) {
      showToast(`赔付单已创建：¥${round2(compAmount)}（演示）`)
      return
    }
    try {
      await compensateAfterSale({ ticketId: Number(ticketId), compType: 1, compAmount: round2(compAmount), reasonCode })
      showToast(`赔付单已创建：¥${round2(compAmount)}，待发放`)
      await loadAfterSales()
    } catch (error) {
      showToast(toApiError(error).message, true)
    }
  }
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
      const has = (code: string) => permissions.value.includes(code)
      const [membersData, skusData, inventoryData, batchesData, ordersData] = await Promise.all([
        has('member:view') ? settle('会员', () => listMembers({ current: 1, size: 200 })) : Promise.resolve(undefined),
        has('art:sku:view') ? settle('商品', () => listSkus({ pageNo: 1, pageSize: 500 })) : Promise.resolve(undefined),
        has('stk:inventory:view') ? settle('库存', () => listInventory()) : Promise.resolve(undefined),
        has('stk:batch:view') ? settle('批次', () => listBatches()) : Promise.resolve(undefined),
        has('oms:order:view') ? settle('订单', () => listOrders({ page: 1, size: 200 })) : Promise.resolve(undefined),
      ])

      const skus = buildSkuMap(skusData)
      if (membersData !== undefined) members.value = asRecordList(membersData).map(mapMemberVo)
      if (inventoryData !== undefined) inventory.value = asRecordList(inventoryData).map((vo) => mapInventoryVo(vo, skus))
      // 真实商品目录 → 收银台 Product；库存行补充可售量文案
      if (skusData !== undefined) {
        const invBySku = new Map<string, number>()
        for (const vo of asRecordList(inventoryData)) {
          invBySku.set(strOf(vo.skuId), numOf(vo.availableQty))
        }
        products.value = asRecordList(skusData).map((vo) => mapSkuToProduct(vo, invBySku))
        setProductCatalog(products.value)
        ensureLooseSelection()
      }
      if (batchesData !== undefined) batches.value = asRecordList(batchesData).map((vo) => mapBatchVo(vo, skus))
      if (ordersData !== undefined) orders.value = asRecordList(ordersData).map(mapOrderVo)
    } finally {
      bizLoading.value = false
    }

    return { ok: failed.length === 0, failed }
  }

  /* ---------------- 收银台 ---------------- */
  const posSubmitting = ref(false)

  /** 商品映射后 id 即后端 SKU 主键；mock 模式仍按商品名回查库存 */
  const skuIdOfPid = (pid: string): string => {
    if (IS_API_MODE) return pid
    const p = productById(pid)
    if (!p) return ''
    return inventory.value.find((row) => row.name === p.name)?.skuId ?? ''
  }

  /** 保证 currentLoose 指向一个存在的散称商品 */
  const ensureLooseSelection = () => {
    const loose = products.value.filter((p) => p.loose)
    if (!loose.length) {
      currentLoose.value = ''
      return
    }
    if (!loose.some((p) => p.id === currentLoose.value)) {
      currentLoose.value = loose[0].id
    }
  }

  const initialLines = (): TicketLine[] =>
    IS_API_MODE
      ? []
      : [
          { uid: 1, pid: 'apple', skuId: skuIdOfPid('apple'), qty: 1, weight: 1.24 },
          { uid: 2, pid: 'strawberry', skuId: skuIdOfPid('strawberry'), qty: 1 },
          { uid: 3, pid: 'cut', skuId: skuIdOfPid('cut'), qty: 1 },
        ]
  const posLines = ref<TicketLine[]>(initialLines())
  const posMemberId = ref<string | null>(IS_API_MODE ? null : 'm1')
  const posCouponId = ref<string | null>(IS_API_MODE ? null : 'pos1')
  const posPay = ref<PayMethod>('wechat')
  const posCategory = ref('全部')
  const posSearch = ref('')
  const currentLoose = ref(IS_API_MODE ? '' : 'apple')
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
    if (!p) {
      showToast('未找到该商品，请刷新商品目录后重试', true)
      return
    }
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
  const chooseMember = async (id: string | null) => {
    const member = id ? members.value.find((m) => m.id === id) ?? null : null
    posMemberId.value = member?.id ?? null
    posCouponId.value = null
    closeModal()
    showToast(member ? `已识别会员：${member.name} · ${levelOf(member).short}` : '已按散客结算')
    await loadMemberCoupons()
  }

  /** 加载当前会员可用券（门槛按会员价/临期折价后金额判断，由后端计算实扣额） */
  const loadMemberCoupons = async () => {
    if (!IS_API_MODE) return
    const mid = posMemberId.value
    if (!mid) {
      coupons.value = []
      setCouponCatalog(coupons.value)
      return
    }
    try {
      const member = members.value.find((m) => m.id === mid) ?? null
      const orderAmount = calcTotals(posLines.value, member, null).after
      const data = await listUsableCoupons({
        memberId: Number(mid),
        storeId: Number(currentStoreId.value) || undefined,
        orderAmount,
      })
      coupons.value = asRecordList(data).map(mapMemberCoupon)
      setCouponCatalog(coupons.value)
      if (posCouponId.value && !coupons.value.some((c) => c.id === posCouponId.value)) {
        posCouponId.value = null
      }
    } catch (error) {
      coupons.value = []
      setCouponCatalog(coupons.value)
      console.warn(`[loadMemberCoupons] 可用券加载失败：${toApiError(error).message}`)
    }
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
  /** 本地兜底结算（mock 模式或离线现金）：不触达后端 */
  const finalizeLocal = (method: PayMethod, received: number) => {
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

  /**
   * 收银结算：api 模式真实调用 建单→发起支付→支付回调→扣库存→积分，金额/单号以后端为准。
   * 任一关键步骤失败即提示并保留购物单（可重试），不静默成功。
   */
  const finalizeSale = async (method: PayMethod, received = 0) => {
    if (!posLines.value.length) {
      showToast('购物单为空', true)
      return
    }
    if (!IS_API_MODE || offline.value) {
      finalizeLocal(method, received)
      return
    }
    if (posSubmitting.value) return

    const member = posMemberId.value
      ? members.value.find((m) => m.id === posMemberId.value) ?? null
      : null
    const storeIdNum = Number(currentStoreId.value) || 1
    const memberIdNum = member ? Number(member.id) || 0 : 0
    posSubmitting.value = true
    try {
      // 1. 逐行向 art 取真实成交价（unitPrice 必须与后端计价一致，否则订单复核拒绝）
      const orderItems: Record<string, unknown>[] = []
      const receiptItems: Receipt['items'] = []
      for (const l of posLines.value) {
        const p = productById(l.pid)
        if (!p) throw new Error('清单中存在已失效商品，请移除后重试')
        const skuIdNum = Number(l.skuId || p.id)
        if (!skuIdNum) throw new Error(`商品「${p.name}」缺少 SKU，无法下单`)
        const qty = p.loose ? Number(l.weight) || 0 : l.qty
        if (qty <= 0) throw new Error(`商品「${p.name}」数量/重量异常`)
        let unitPrice = p.price
        let originPrice = p.price
        let discountType = 0
        try {
          const rec = asRecord(
            await calcPrice({ skuId: skuIdNum, storeId: storeIdNum, qty, memberId: memberIdNum || undefined }),
          )
          if (rec) {
            unitPrice = numOf(rec.unitPrice, p.price)
            originPrice = numOf(rec.originPrice, p.price)
            discountType = numOf(rec.discountType, 0)
          }
        } catch (error) {
          throw new Error(`商品「${p.name}」计价失败：${toApiError(error).message}`)
        }
        const factor = p.loose ? qty / 0.5 : qty
        let payAmount = round2(unitPrice * factor)
        if (p.nearExpiry && l.discounted) {
          payAmount = round2(payAmount * 0.7)
          discountType = 5
        }
        orderItems.push({
          skuId: skuIdNum,
          productNameSnap: p.name,
          skuCodeSnap: p.barcode || undefined,
          weighType: p.loose ? 1 : 2,
          qty,
          estNetWeight: p.loose ? qty : undefined,
          unitPrice,
          originPrice,
          discountType,
          discountAmount: 0,
          payAmount,
        })
        receiptItems.push({
          name: p.name,
          meta: p.loose ? `${qty.toFixed(3)}kg × ¥${unitPrice.toFixed(2)}/500g` : `× ${l.qty} · ${p.batch}`,
          amount: payAmount,
          discounted: !!(p.nearExpiry && l.discounted),
        })
      }
      const localTotals = calcTotals(posLines.value, member, posCouponId.value)
      const couponAmount = localTotals.couponOK && localTotals.coupon ? localTotals.couponAmount : 0
      // 券抵扣：从金额最大行扣减（不改 unitPrice，仅影响行实付与应收）
      if (couponAmount > 0 && orderItems.length) {
        let idx = 0
        for (let i = 1; i < orderItems.length; i += 1) {
          if (numOf(orderItems[i].payAmount) > numOf(orderItems[idx].payAmount)) idx = i
        }
        orderItems[idx].payAmount = round2(Math.max(0, numOf(orderItems[idx].payAmount) - couponAmount))
      }
      const memberCouponId =
        member && posCouponId.value && couponAmount > 0 ? Number(posCouponId.value) || 0 : 0

      // 2. 建订单
      const orderNo = strOf(
        await createOrder({
          channel: 1,
          orderType: 3,
          storeId: storeIdNum,
          memberId: memberIdNum,
          platformId: 0,
          memberCouponId,
          items: orderItems,
          receiverName: member?.name || '散客',
          receiverPhone: member?.phone || undefined,
          idempotencyKey: `pos-${storeIdNum}-${Date.now()}-${uidSeq.value}`,
        }),
      )
      if (!orderNo) throw new Error('下单失败：后端未返回订单号')

      // 3. 查订单拿主键与应收金额
      const orderVo = asRecord(await getOrder(orderNo))
      const orderIdNum = numOf(orderVo?.id)
      const receivable = numOf(
        orderVo?.receivableAmount,
        round2(orderItems.reduce((s, i) => s + numOf(i.payAmount), 0)),
      )
      if (!orderIdNum) throw new Error('订单已创建但查询详情失败，请到订单页核对后重试')

      // 4. 发起支付（POS 渠道后端已按现金建单，同单同渠道同金额幂等取回 payNo）
      const payVo = asRecord(
        await createPayment({ orderId: orderIdNum, payChannel: 1, payAmount: receivable, storeId: storeIdNum, memberId: memberIdNum }),
      )
      const payNo = strOf(payVo?.payNo)
      if (!payNo) throw new Error('发起支付失败：后端未返回支付流水号')

      // 5. 支付回调置成功（真实渠道验签为后端 TODO，此处走演示成功回执完成闭环）
      await paymentCallback({
        channel: 'PLATFORM',
        platformTradeNo: `POS-${payNo}-${Date.now()}`,
        outTradeNo: payNo,
        amount: receivable,
        tradeStatus: 'SUCCESS',
        feeAmount: 0,
        sign: 'sign-demo',
        paidTime: nowDateTime(),
        rawBody: '{"trade_state":"SUCCESS","source":"pos"}',
      })

      // 6. 扣减库存（下单时 oms 已锁定，支付成功后结转已扣减）
      let stockOk = true
      try {
        await deductInventory({ orderId: orderIdNum, orderNo })
      } catch (error) {
        stockOk = false
        console.warn(`[finalizeSale] 库存扣减失败 orderNo=${orderNo}：${toApiError(error).message}`)
      }

      // 7. 会员积分（真实写入 crm；消费获积 changeType=1）
      let pointsGained = 0
      if (member && memberIdNum > 0) {
        pointsGained = Math.floor(receivable * levelOf(member).pointsRate)
        if (pointsGained > 0) {
          try {
            await changeMemberPoints(memberIdNum, {
              pointsChange: pointsGained,
              changeType: 1,
              source: 'ORDER',
              refNo: orderNo,
              amountBase: receivable,
              remark: '门店收银消费获积',
            })
            members.value = members.value.map((m) =>
              m.id === member.id ? { ...m, points: m.points + pointsGained } : m,
            )
          } catch (error) {
            pointsGained = 0
            console.warn(`[finalizeSale] 积分写入失败 orderNo=${orderNo}：${toApiError(error).message}`)
          }
        }
      }

      const change = method === 'cash' ? Math.max(0, round2(received - receivable)) : 0
      const receipt: Receipt = {
        slip: orderNo,
        trade: payNo,
        time: nowHM(),
        member: member ? { ...member } : null,
        items: receiptItems,
        base: localTotals.base,
        memberSaving: localTotals.memberSaving,
        expirySaving: localTotals.expirySaving,
        coupon: couponAmount > 0 ? localTotals.coupon ?? null : null,
        couponAmount,
        payable: receivable,
        payName: PAY_NAME[method],
        received: method === 'cash' ? received : null,
        change,
        points: pointsGained,
        offline: false,
        seq: ticketSeq.value,
      }
      ticketSeq.value += 1
      lastReceipt.value = receipt
      modal.value = { type: 'receipt', receipt }
      if (!stockOk) showToast('收款成功，但库存扣减失败，请门店盘点复核', true)
      else showToast(`收款成功 · 订单 ${orderNo}`)
    } catch (error) {
      // 失败保留购物单与当前弹窗，便于修正后重试；不静默成功
      showToast(toApiError(error).message || '收款失败，请重试', true)
    } finally {
      posSubmitting.value = false
    }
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

    if (!IS_API_MODE) {
      // mock 兜底：高于成本线直接生效，低于成本线走本地审批
      if (!below) {
        batches.value = batches.value.map((x) =>
          x.id === id ? { ...x, newPrice, appliedRate: rate, status: '已折价' as BatchStatus } : x,
        )
        addExpiryLog(`${b.name} ${b.batch} 已折价（${rateText}），新价 ¥${newPrice.toFixed(2)}`)
        closeModal()
        showToast(`已折价：${b.name} 新价 ¥${newPrice.toFixed(2)}`)
        return
      }
      try {
        const outcome = await submitBizApproval({ bizType: 'PRICE', bizId, bizNo: b.batch, applyEmpId: employee.value.id, applyAmount: amount, limit: approvalLimit.value, snapshot })
        pushAdminApproval({ approvalNo: outcome.approvalNo, bizType: 'PRICE', bizId, bizNo: b.batch, applyEmpId: employee.value.id, applyEmpName: employee.value.name, applyAmount: amount, passed: outcome.passed, auto: outcome.auto, snapshot })
        const status: BatchStatus = outcome.passed ? '已折价' : '审批中'
        batches.value = batches.value.map((x) => (x.id === id ? { ...x, newPrice, appliedRate: rate, status } : x))
        addExpiryLog(outcome.passed ? `${b.name} ${b.batch} 折价 ${rateText} 已通过审批（${outcome.approvalNo}）` : `${b.name} ${b.batch} 折价 ${rateText} 低于成本线，已提交审批（${outcome.approvalNo}）`)
        closeModal()
        showToast(outcome.passed ? `审批已通过（${outcome.approvalNo}）：${b.name} 新价 ¥${newPrice.toFixed(2)}` : `已提交店长审批（${outcome.approvalNo}）`)
      } catch (error) {
        showToast(toApiError(error).message, true)
      }
      return
    }

    // api 模式：BR-07 改价须审批留痕，通过后调用 art 临期折价写价格方案
    try {
      const outcome = await submitBizApproval({ bizType: 'PRICE', bizId, bizNo: b.batch, applyEmpId: employee.value.id, applyAmount: amount, limit: approvalLimit.value, snapshot })
      pushAdminApproval({ approvalNo: outcome.approvalNo, bizType: 'PRICE', bizId, bizNo: b.batch, applyEmpId: employee.value.id, applyEmpName: employee.value.name, applyAmount: amount, passed: outcome.passed, auto: outcome.auto, snapshot })
      if (!outcome.passed) {
        batches.value = batches.value.map((x) => (x.id === id ? { ...x, newPrice, appliedRate: rate, status: '审批中' as BatchStatus } : x))
        addExpiryLog(`${b.name} ${b.batch} 折价 ${rateText} 已提交审批（${outcome.approvalNo}）`)
        closeModal()
        showToast(`折价已提交审批（${outcome.approvalNo}），通过后自动生效`)
        return
      }
      const approvalId = Number(outcome.approvalNo) || Number(bizId)
      await applyNearExpiryDiscount({ batchId: Number(b.id), rate, approvalId })
      batches.value = batches.value.map((x) => (x.id === id ? { ...x, newPrice, appliedRate: rate, status: '已折价' as BatchStatus } : x))
      addExpiryLog(`${b.name} ${b.batch} 已折价（${rateText}），新价 ¥${newPrice.toFixed(2)}（审批 ${outcome.approvalNo}）`)
      closeModal()
      showToast(`已折价：${b.name} 新价 ¥${newPrice.toFixed(2)}`)
    } catch (error) {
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
      if (!outcome.passed) {
        batches.value = batches.value.map((x) => (x.id === id ? { ...x, status: '审批中' as BatchStatus } : x))
        addExpiryLog(`${b.name} ${b.batch} 报损 ¥${amount.toFixed(2)} 已提交审批（${outcome.approvalNo}）`)
        closeModal()
        showToast(`报损已提交审批（${outcome.approvalNo}），通过后扣减批次库存`)
        return
      }
      if (IS_API_MODE) {
        const approvalId = Number(outcome.approvalNo) || Number(bizId)
        await recordWaste({
          wasteNo: `WS${Date.now()}`,
          storeId: Number(currentStoreId.value) || 1,
          skuId: Number(b.skuId) || 1,
          batchId: Number(b.id) || Number(bizId),
          wasteType: 1,
          wasteQty: b.stock,
          reasonCode: 'ROT',
          evidenceUrl: extra?.remark || undefined,
          approvalId,
          operatorEmpId: Number(employee.value.id) || 1,
          occurTime: nowDateTime(),
        })
      }
      batches.value = batches.value.map((x) => (x.id === id ? { ...x, status: '已报损' as BatchStatus } : x))
      addExpiryLog(`${b.name} ${b.batch} 已报损 ${b.stock} ${b.unit}（${reason}），损耗 ¥${amount.toFixed(2)}（${outcome.approvalNo}）`)
      closeModal()
      showToast(`已报损：${b.name}，损耗 ¥${amount.toFixed(2)} · 单号 ${outcome.approvalNo}`)
    } catch (error) {
      showToast(toApiError(error).message, true)
    }
  }

  /** 批次停售（真实调用 stk stop-sale） */
  const stopSaleBatch = async (id: string, reason = '临期停售') => {
    const b = batches.value.find((x) => x.id === id)
    if (!b) return
    if (!IS_API_MODE) {
      batches.value = batches.value.map((x) => (x.id === id ? { ...x, status: '已报损' as BatchStatus } : x))
      showToast(`${b.name} ${b.batch} 已停售`)
      return
    }
    try {
      await stopSale(b.batch, { reason })
      batches.value = batches.value.map((x) => (x.id === id ? { ...x, status: '已报损' as BatchStatus } : x))
      addExpiryLog(`${b.name} ${b.batch} 已停售（${reason}）`)
      showToast(`已停售：${b.name} ${b.batch}`)
    } catch (error) {
      showToast(toApiError(error).message, true)
    }
  }
  const advanceOrder = async (no: string) => {
    const o = orders.value.find((x) => x.no === no)
    if (!o) return
    if (!IS_API_MODE) {
      if (o.status === '待打包') {
        orders.value = orders.value.map((x) => (x.no === no ? { ...x, status: '配送中' } : x))
        showToast(`${no} 已交接出库，骑手已接单`)
      } else if (o.status === '配送中') {
        orders.value = orders.value.map((x) => (x.no === no ? { ...x, status: '已完成' } : x))
        showToast(`${no} 已确认送达，顾客将收到评价邀请`)
      }
      return
    }
    try {
      const deliveries = asRecordList(await listDeliveries({ storeId: Number(currentStoreId.value) || 1, size: 200 }))
      const d = deliveries.find((dv) => strOf(dv.orderId) === String(o.orderId))
      if (!d) throw new Error('未找到该订单的配送单，无法推进')
      const deliveryNo = strOf(d.deliveryNo)
      if (o.status === '待打包') {
        await dispatchDelivery(deliveryNo, { riderEmpId: Number(employee.value.id) || undefined, riderName: '门店配送', packageNo: `DF${no}` })
        try {
          await pickupDelivery(deliveryNo)
        } catch (error) {
          console.warn(`[advanceOrder] 骑手取货失败 deliveryNo=${deliveryNo}：${toApiError(error).message}`)
        }
        showToast(`${no} 已派单交接出库`)
      } else if (o.status === '配送中') {
        await signDelivery(deliveryNo, { signStatus: 1 })
        showToast(`${no} 已确认送达，订单已完成`)
      }
      await reloadOrders()
    } catch (error) {
      showToast(toApiError(error).message || '订单推进失败，请刷新后重试', true)
    }
  }
  const confirmPick = async (no: string, weights: number[]) => {
    const o = orders.value.find((x) => x.no === no)
    if (!o) return
    if (weights.some((w) => w <= 0)) {
      showToast('实称重量必须大于 0', true)
      return
    }
    if (!IS_API_MODE) {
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
      showToast(`拣货完成 · 已转待打包${Math.abs(diff) > 0.01 ? `，差额 ${diff > 0 ? '+' : ''}¥${diff.toFixed(2)}` : ''}`)
      return
    }
    try {
      const orderVo = asRecord(await getOrder(no))
      const orderId = numOf(orderVo?.id)
      const rawItems = asRecordList(orderVo?.items)
      if (!orderId || !rawItems.length) throw new Error('订单明细获取失败')
      const tasks = asRecordList(await listPickTasksByOrder(orderId))
      const task = tasks.find((t) => numOf(t.status) !== 3) ?? tasks[0]
      if (!task) throw new Error('未找到拣货任务')
      const taskNo = strOf(task.taskNo)
      const empId = Number(employee.value.id) || 1
      if (numOf(task.status) === 0) await startPickTask(taskNo, { pickerEmpId: empId })
      const lines = rawItems.map((it, idx) => ({
        orderItemId: numOf(it.id),
        netWeight: numOf(it.weighType) === 1 ? Number(weights[idx] ?? numOf(it.estNetWeight)) : undefined,
        tareWeight: numOf(it.tareWeight) || undefined,
        shortage: false,
      }))
      await submitPick(taskNo, { pickerEmpId: empId, checkerEmpId: empId, lines })
      closeModal()
      showToast(`拣货已提交复核：${no}`)
      await reloadOrders()
    } catch (error) {
      showToast(toApiError(error).message || '拣货提交失败，请重试', true)
    }
  }
  const confirmReplenish = async (id: string, qty: number) => {
    const i = inventory.value.find((x) => x.id === id)
    if (!i) return
    if (qty <= 0) {
      showToast('补货量必须大于 0', true)
      return
    }
    if (!IS_API_MODE) {
      inventory.value = inventory.value.map((x) => (x.id === id ? { ...x, transit: x.transit + qty, sync: '待同步' } : x))
      closeModal()
      showToast(`已提交补货 ${qty} ${i.unit}，预计明天 06:00 到店`)
      return
    }
    try {
      const suggestions = await bizRequest<unknown>('pur', {
        method: 'GET',
        url: '/purchase-orders/replenish-suggestions',
        params: { storeId: Number(currentStoreId.value) || 1 },
      })
      const count = Array.isArray(suggestions) ? suggestions.length : 0
      inventory.value = inventory.value.map((x) => (x.id === id ? { ...x, transit: x.transit + qty, sync: '待同步' } : x))
      closeModal()
      showToast(`补货建议已同步（建议 ${count} 条），补货 ${qty} ${i.unit} 已登记在途`)
    } catch (error) {
      showToast(toApiError(error).message || '补货建议获取失败', true)
    }
  }
  const issueCoupon = async (memberId: string, title: string) => {
    const m = members.value.find((x) => x.id === memberId)
    if (!m) return
    if (!IS_API_MODE) {
      members.value = members.value.map((x) => (x.id === memberId ? { ...x, coupons: x.coupons + 1 } : x))
      modal.value = { type: 'memberDetail', id: memberId }
      showToast(`已向 ${m.name} 发放「${title}」，券包共 ${m.coupons + 1} 张`)
      return
    }
    try {
      const tpls = asRecordList(await listCouponTemplates({ current: 1, size: 100, status: 1 }))
      const tpl = tpls.find((t) => strOf(t.couponName).includes(title)) ?? (tpls.length === 1 ? tpls[0] : null)
      if (!tpl) throw new Error(`未找到与「${title}」匹配的可用券模板，请到营销后台配置`)
      await apiIssueCoupon(strOf(tpl.id), { couponId: Number(tpl.id), memberIds: [Number(memberId)], channel: 'POS' })
      modal.value = { type: 'memberDetail', id: memberId }
      showToast(`已向 ${m.name} 发放「${strOf(tpl.couponName)}」`)
    } catch (error) {
      showToast(toApiError(error).message, true)
    }
  }
  const registerMember = async ({ phone, name }: { phone: string; name: string }): Promise<string | null> => {
    if (members.value.some((m) => m.phone === phone)) return '该手机号已注册，请直接识别会员（MBR_002）'
    if (!name || name.length > 50) return '昵称需为 1–50 个字'
    if (!IS_API_MODE) {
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
    try {
      const vo = asRecord(
        await apiRegisterMember({
          phone,
          nickname: name,
          registerChannel: 'POS',
          registerStoreId: Number(currentStoreId.value) || undefined,
        }),
      )
      const member = mapMemberVo(vo ?? {})
      members.value = [member, ...members.value.filter((x) => x.id !== member.id)]
      modal.value = null
      showToast(`会员注册成功：${member.name}`)
      return null
    } catch (error) {
      return toApiError(error).message
    }
  }

  /** 人工调整会员积分（POST /members/{id}/points，changeType=5 人工调整） */
  const adjustMemberPoints = async (memberId: string, pointsChange: number, remark?: string) => {
    if (!pointsChange) {
      showToast('积分变动不能为 0', true)
      return
    }
    if (!IS_API_MODE) {
      members.value = members.value.map((x) => (x.id === memberId ? { ...x, points: x.points + pointsChange } : x))
      showToast('积分已调整（演示）')
      return
    }
    try {
      await changeMemberPoints(Number(memberId), {
        pointsChange,
        changeType: 5,
        source: 'MANUAL',
        refNo: `MANUAL-${memberId}-${Date.now()}`,
        remark: remark ?? '门店人工调整',
      })
      const data = await listMembers({ current: 1, size: 200 })
      members.value = asRecordList(data).map(mapMemberVo)
      showToast(`积分已调整：${pointsChange > 0 ? '+' : ''}${pointsChange}`)
    } catch (error) {
      showToast(toApiError(error).message, true)
    }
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
    afterSales,
    inventory,
    products,
    coupons,
    couponTemplates,
    bizLoading,
    refreshBizData,
    expiryLogs,
    addExpiryLog,
    /* 收银台 */
    posSubmitting,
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
    stopSaleBatch,
    advanceOrder,
    confirmPick,
    confirmReplenish,
    issueCoupon,
    issueCouponById,
    loadCouponTemplates,
    createCompensation,
    memberBalanceInfo,
    memberBalanceRecords,
    loadMemberBalance,
    loadMemberBalanceRecords,
    rechargeMemberBalance,
    registerMember,
    adjustMemberPoints,
    reloadOrders,
    loadAfterSales,
    createAfterSaleTicket,
    processAfterSaleTicket,
    verifyPickupOrder,
  }
})

/** 供页面复用的派生计算：当前购物单小计 */
export const selectPosTotals = (s: ReturnType<typeof useAppStore>) => {
  const member = s.posMemberId ? s.members.find((m) => m.id === s.posMemberId) ?? null : null
  return calcTotals(s.posLines, member, s.posCouponId)
}

/** 行原价（用于临期折价提示） */
export { lineBase, lineNet }
