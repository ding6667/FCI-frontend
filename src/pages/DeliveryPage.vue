<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage from '@/components/OpsPage.vue'
import {
  cancelDelivery,
  createDelivery,
  dispatchDelivery,
  getDelivery,
  listDeliveries,
  pickupDelivery,
  signDelivery,
} from '@/api/biz/oms'
import { money } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'

/** 配送单视图（对齐后端 DeliveryVO 字段） */
interface DeliveryVo {
  id?: number
  deliveryNo: string
  orderId?: number
  storeId?: number
  platformId?: number
  areaId?: number
  deliveryType?: number
  riderName?: string
  riderPhone?: string
  riderEmpId?: number
  packageNo?: string
  distanceKm?: number
  promiseArriveTime?: string
  dispatchTime?: string
  pickupTime?: string
  arriveTime?: string
  signStatus?: number
  overtimeMinutes?: number
  deliveryFee?: number
  abnormalReason?: string
  status: number
  createTime?: string
}

const STATUS: Record<number, { label: string; cls: string }> = {
  0: { label: '待派单', cls: 'tag-amber' },
  1: { label: '已派单', cls: 'tag-soft' },
  2: { label: '取货中', cls: 'tag-soft' },
  3: { label: '配送中', cls: 'tag-soft' },
  4: { label: '已送达', cls: 'tag-green' },
  5: { label: '已完成', cls: 'tag-green' },
  6: { label: '已取消', cls: 'tag-red' },
}
const SIGN: Record<number, string> = { 0: '未签收', 1: '已签收', 2: '拒收', 3: '超时未签' }
const TYPE: Record<number, string> = { 1: '自营骑手', 2: '第三方平台', 3: '顾客自提' }

const SEGS = [0, 1, 2, 3, 4, 5, 6]

const app = useAppStore()
const storeId = () => Number(app.currentStoreId) || 1
const empId = () => Number(app.employee.id) || 1

const rows = ref<DeliveryVo[]>([])
const total = ref(0)
const page = ref(1)
const size = 10
const status = ref(0)
const loading = ref(false)
const busy = ref(false)
const error = ref('')

const fmt = (value?: string): string => (value ? value.replace('T', ' ').slice(0, 16) : '—')
const tagOf = (s: number) => STATUS[s] ?? { label: `状态 ${s}`, cls: 'tag-soft' }

function listMeta(value: unknown): { rows: Record<string, unknown>[]; total: number } {
  const rec = value && typeof value === 'object' ? (value as Record<string, unknown>) : undefined
  let list: Record<string, unknown>[] = []
  if (Array.isArray(value)) list = value as Record<string, unknown>[]
  else if (rec) {
    for (const key of ['records', 'list', 'rows', 'content']) {
      if (Array.isArray(rec[key])) {
        list = rec[key] as Record<string, unknown>[]
        break
      }
    }
  }
  const n = rec ? Number(rec.total ?? rec.totalElements ?? list.length) : list.length
  return { rows: list, total: Number.isFinite(n) ? n : list.length }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await listDeliveries({ storeId: storeId(), status: status.value, page: page.value, size })
    const meta = listMeta(data)
    rows.value = meta.rows as unknown as DeliveryVo[]
    total.value = meta.total
  } catch (err) {
    error.value = (err as Error).message || '配送单加载失败'
    app.showToast(`配送单加载失败：${error.value}`, true)
  } finally {
    loading.value = false
  }
}

onMounted(load)

const setStatus = (s: number) => {
  status.value = s
  page.value = 1
  void load()
}
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))
const goto = (p: number) => {
  if (p < 1 || p > totalPages.value || p === page.value) return
  page.value = p
  void load()
}

const stats = computed(() => {
  const count = (s: number) => rows.value.filter((r) => r.status === s).length
  return [
    { label: '待派单', value: count(0), unit: '单', tone: 'warn' as const },
    { label: '已派单', value: count(1), unit: '单' },
    { label: '配送中', value: count(3), unit: '单' },
    { label: '已送达', value: count(4), unit: '单', tone: 'green' as const },
  ]
})

type Dialog =
  | { type: 'dispatch'; row: DeliveryVo }
  | { type: 'pickup'; row: DeliveryVo }
  | { type: 'arrive'; row: DeliveryVo }
  | { type: 'cancel'; row: DeliveryVo }
  | { type: 'detail'; row: DeliveryVo }
  | { type: 'create' }
  | null

const dialog = ref<Dialog>(null)

const dispatchForm = ref({ riderEmpId: empId(), riderName: '', riderPhone: '', packageNo: '' })
const arriveForm = ref({ signStatus: 1, abnormalReason: '' })
const cancelForm = ref({ reason: '' })
const createForm = ref({
  orderId: undefined as number | undefined,
  deliveryType: 1,
  platformId: undefined as number | undefined,
  areaId: undefined as number | undefined,
  promiseArriveTime: '',
  distanceKm: undefined as number | undefined,
  deliveryFee: undefined as number | undefined,
})
const formError = ref('')

function openDispatch(row: DeliveryVo) {
  dispatchForm.value = { riderEmpId: empId(), riderName: '', riderPhone: '', packageNo: row.packageNo ?? '' }
  formError.value = ''
  dialog.value = { type: 'dispatch', row }
}
function openPickup(row: DeliveryVo) {
  formError.value = ''
  dialog.value = { type: 'pickup', row }
}
function openArrive(row: DeliveryVo) {
  arriveForm.value = { signStatus: 1, abnormalReason: '' }
  formError.value = ''
  dialog.value = { type: 'arrive', row }
}
function openCancel(row: DeliveryVo) {
  cancelForm.value = { reason: '' }
  formError.value = ''
  dialog.value = { type: 'cancel', row }
}
function openDetail(row: DeliveryVo) {
  dialog.value = { type: 'detail', row }
}
function openCreate() {
  createForm.value = {
    orderId: undefined,
    deliveryType: 1,
    platformId: undefined,
    areaId: undefined,
    promiseArriveTime: '',
    distanceKm: undefined,
    deliveryFee: undefined,
  }
  formError.value = ''
  dialog.value = { type: 'create' }
}

const toIso = (value: string): string | undefined => {
  if (!value) return undefined
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? undefined : d.toISOString()
}

async function run(task: () => Promise<unknown>, okMessage: string) {
  busy.value = true
  try {
    await task()
    dialog.value = null
    app.showToast(okMessage)
    await load()
  } catch (err) {
    formError.value = (err as Error).message || '操作失败'
    app.showToast(formError.value, true)
  } finally {
    busy.value = false
  }
}

function submitDispatch() {
  if (dialog.value?.type !== 'dispatch') return
  if (!dispatchForm.value.riderName.trim()) {
    formError.value = '请填写骑手姓名'
    return
  }
  const no = dialog.value.row.deliveryNo
  void run(
    () =>
      dispatchDelivery(no, {
        riderEmpId: Number(dispatchForm.value.riderEmpId) || undefined,
        riderName: dispatchForm.value.riderName.trim(),
        riderPhone: dispatchForm.value.riderPhone.trim(),
        packageNo: dispatchForm.value.packageNo.trim(),
      }),
    `${no} 已派单`,
  )
}

function submitPickup() {
  if (dialog.value?.type !== 'pickup') return
  const no = dialog.value.row.deliveryNo
  void run(() => pickupDelivery(no), `${no} 骑手已取货，进入配送中`)
}

function submitArrive() {
  if (dialog.value?.type !== 'arrive') return
  const no = dialog.value.row.deliveryNo
  void run(
    () =>
      signDelivery(no, {
        signStatus: arriveForm.value.signStatus,
        abnormalReason: arriveForm.value.abnormalReason.trim(),
      }),
    `${no} 已登记送达`,
  )
}

function submitCancel() {
  if (dialog.value?.type !== 'cancel') return
  const no = dialog.value.row.deliveryNo
  void run(() => cancelDelivery(no, { reason: cancelForm.value.reason.trim() }), `${no} 已取消`)
}

function submitCreate() {
  if (!createForm.value.orderId) {
    formError.value = '请填写订单ID（仅配送中订单可建配送单）'
    return
  }
  void run(
    () =>
      createDelivery({
        orderId: Number(createForm.value.orderId),
        deliveryType: Number(createForm.value.deliveryType) || 1,
        platformId: createForm.value.platformId ? Number(createForm.value.platformId) : undefined,
        areaId: createForm.value.areaId ? Number(createForm.value.areaId) : undefined,
        promiseArriveTime: toIso(createForm.value.promiseArriveTime),
        distanceKm: createForm.value.distanceKm ? Number(createForm.value.distanceKm) : undefined,
        deliveryFee: createForm.value.deliveryFee ? Number(createForm.value.deliveryFee) : undefined,
      }),
    '配送单已创建',
  )
}

async function refreshDetail(row: DeliveryVo) {
  try {
    const vo = (await getDelivery(row.deliveryNo)) as DeliveryVo
    dialog.value = { type: 'detail', row: { ...row, ...vo } }
  } catch (err) {
    app.showToast(`详情加载失败：${(err as Error).message}`, true)
  }
}
</script>

<template>
  <OpsPage
    eyebrow="DELIVERY · 派单 / 取货 / 送达签收"
    title="配送履约。"
    description="按门店与状态跟踪配送单：待派单→派单→骑手取货→配送中→送达签收，超时按 BR-21 记录；已完成/已取消不可取消。"
    :stats="stats"
  >
    <template #date><span>当前门店</span><b>{{ storeId() }} 号店</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
      <button class="btn btn-primary" @click="openCreate"><Icon name="i-plus" />新建配送单</button>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head">
        <div><div class="panel-title"><em>01</em>配送单</div><div class="panel-sub">状态由后端流转，前端只展示可用操作</div></div>
      </div>

      <div class="filter-row">
        <div class="seg">
          <button v-for="s in SEGS" :key="s" :class="status === s ? 'on' : ''" @click="setStatus(s)">
            {{ STATUS[s].label }}
          </button>
        </div>
        <div class="filter-tools">
          <span class="sub" style="margin-top: 0">共 {{ total }} 条</span>
        </div>
      </div>

      <div class="notice amber" v-if="error"><Icon name="i-warn" /><span>{{ error }}</span></div>

      <div class="table-wrap">
        <table class="data-table dense" style="min-width: 1080px">
          <thead>
            <tr>
              <th>配送单号</th>
              <th>订单</th>
              <th>运力 / 骑手</th>
              <th>包裹号</th>
              <th>距离</th>
              <th>承诺送达</th>
              <th>状态</th>
              <th style="text-align: right">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading">
              <td colspan="8"><div class="table-empty">加载中…</div></td>
            </tr>
            <template v-else-if="rows.length">
              <tr v-for="row in rows" :key="row.deliveryNo">
                <td><span class="num">{{ row.deliveryNo }}</span><span class="sub">创建 {{ fmt(row.createTime) }}</span></td>
                <td><span class="num">#{{ row.orderId }}</span></td>
                <td>
                  {{ TYPE[row.deliveryType ?? 1] ?? '—' }}
                  <span class="sub">{{ row.riderName || '未派单' }} {{ row.riderPhone || '' }}</span>
                </td>
                <td><span class="num" style="font-size: 9.5px">{{ row.packageNo || '—' }}</span></td>
                <td>{{ row.distanceKm != null ? `${money(row.distanceKm)} km` : '—' }}</td>
                <td><span class="num">{{ fmt(row.promiseArriveTime) }}</span><span class="sub">超时 {{ row.overtimeMinutes ?? 0 }} 分钟</span></td>
                <td>
                  <span :class="`tag ${tagOf(row.status).cls}`">{{ tagOf(row.status).label }}</span>
                  <span v-if="row.signStatus != null" class="sub">{{ SIGN[row.signStatus] }}</span>
                </td>
                <td>
                  <div class="row-actions">
                    <button class="action-link" @click="openDetail(row); refreshDetail(row)">详情</button>
                    <button v-if="row.status === 0" class="action-link" @click="openDispatch(row)">派单</button>
                    <button v-if="row.status === 1" class="action-link" @click="openPickup(row)">骑手取货</button>
                    <button v-if="row.status === 3" class="action-link" @click="openArrive(row)">送达签收</button>
                    <button v-if="row.status !== 5 && row.status !== 6" class="action-link red" @click="openCancel(row)">取消</button>
                  </div>
                </td>
              </tr>
            </template>
            <tr v-else>
              <td colspan="8"><div class="table-empty">当前状态暂无配送单</div></td>
            </tr>
          </tbody>
        </table>
        <div class="table-foot">
          <span>第 {{ page }} / {{ totalPages }} 页 · 每页 {{ size }} 条</span>
          <span>
            <button class="action-link" @click="goto(page - 1)">上一页</button>
            <button class="action-link" @click="goto(page + 1)">下一页</button>
          </span>
        </div>
      </div>
    </section>

    <!-- 详情 -->
    <ModalShell v-if="dialog?.type === 'detail'" :on-close="() => (dialog = null)" width="min(560px,100%)">
      <ModalHead kicker="DELIVERY DETAIL" :title="dialog.row.deliveryNo" :sub="`订单 #${dialog.row.orderId}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">状态</span><input class="field" readonly :value="tagOf(dialog.row.status).label" /></label>
          <label><span class="field-label">运力类型</span><input class="field" readonly :value="TYPE[dialog.row.deliveryType ?? 1] ?? '—'" /></label>
          <label><span class="field-label">骑手</span><input class="field" readonly :value="dialog.row.riderName || '未派单'" /></label>
          <label><span class="field-label">骑手电话</span><input class="field" readonly :value="dialog.row.riderPhone || '—'" /></label>
          <label><span class="field-label">包裹号</span><input class="field" readonly :value="dialog.row.packageNo || '—'" /></label>
          <label><span class="field-label">配送距离(km)</span><input class="field" readonly :value="dialog.row.distanceKm != null ? money(dialog.row.distanceKm) : '—'" /></label>
          <label><span class="field-label">承诺送达</span><input class="field" readonly :value="fmt(dialog.row.promiseArriveTime)" /></label>
          <label><span class="field-label">派车时间</span><input class="field" readonly :value="fmt(dialog.row.dispatchTime)" /></label>
          <label><span class="field-label">取货时间</span><input class="field" readonly :value="fmt(dialog.row.pickupTime)" /></label>
          <label><span class="field-label">送达时间</span><input class="field" readonly :value="fmt(dialog.row.arriveTime)" /></label>
          <label><span class="field-label">签收状态</span><input class="field" readonly :value="SIGN[dialog.row.signStatus ?? 0]" /></label>
          <label><span class="field-label">超时分钟</span><input class="field" readonly :value="String(dialog.row.overtimeMinutes ?? 0)" /></label>
          <label><span class="field-label">运力成本(元)</span><input class="field" readonly :value="money(dialog.row.deliveryFee)" /></label>
          <label class="full"><span class="field-label">异常原因</span><input class="field" readonly :value="dialog.row.abnormalReason || '—'" /></label>
        </div>
      </div>
      <ModalFoot><button class="btn btn-primary" @click="dialog = null">关闭</button></ModalFoot>
    </ModalShell>

    <!-- 派单 -->
    <ModalShell v-if="dialog?.type === 'dispatch'" :on-close="() => (dialog = null)">
      <ModalHead kicker="DISPATCH" title="派单" :sub="`配送单 ${dialog.row.deliveryNo}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">骑手员工ID</span><input class="field" type="number" v-model.number="dispatchForm.riderEmpId" /></label>
          <label><span class="field-label">骑手姓名</span><input class="field" v-model="dispatchForm.riderName" placeholder="必填" /></label>
          <label><span class="field-label">骑手电话</span><input class="field" v-model="dispatchForm.riderPhone" /></label>
          <label><span class="field-label">包裹号</span><input class="field" v-model="dispatchForm.packageNo" /></label>
        </div>
        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">取消</button>
        <button class="btn btn-primary" :disabled="busy" @click="submitDispatch">确认派单</button>
      </ModalFoot>
    </ModalShell>

    <!-- 骑手取货 -->
    <ModalShell v-if="dialog?.type === 'pickup'" :on-close="() => (dialog = null)" width="min(440px,100%)">
      <ModalHead kicker="PICKUP" title="确认骑手取货？" :sub="`配送单 ${dialog.row.deliveryNo}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="notice soft"><Icon name="i-info" /><span>取货后配送单进入配送中，不可撤回。</span></div>
        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">再想想</button>
        <button class="btn btn-primary" :disabled="busy" @click="submitPickup">确认取货</button>
      </ModalFoot>
    </ModalShell>

    <!-- 送达签收 -->
    <ModalShell v-if="dialog?.type === 'arrive'" :on-close="() => (dialog = null)">
      <ModalHead kicker="ARRIVE" title="送达签收" :sub="`配送单 ${dialog.row.deliveryNo}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">签收状态</span>
            <select class="field" v-model.number="arriveForm.signStatus">
              <option :value="1">已签收</option>
              <option :value="2">拒收（转售后）</option>
              <option :value="3">超时未签</option>
            </select>
          </label>
          <label class="full"><span class="field-label">异常原因</span><input class="field" v-model="arriveForm.abnormalReason" placeholder="拒收/异常时填写" /></label>
        </div>
        <div class="notice amber"><Icon name="i-warn" /><span>已签收将把订单推进至已完成；拒收转入售后流程。</span></div>
        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">取消</button>
        <button class="btn btn-primary" :disabled="busy" @click="submitArrive">确认送达</button>
      </ModalFoot>
    </ModalShell>

    <!-- 取消 -->
    <ModalShell v-if="dialog?.type === 'cancel'" :on-close="() => (dialog = null)" width="min(440px,100%)">
      <ModalHead kicker="CANCEL" title="取消配送单？" :sub="`配送单 ${dialog.row.deliveryNo}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <label><span class="field-label">取消原因</span><input class="field" v-model="cancelForm.reason" /></label>
        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">再想想</button>
        <button class="btn btn-primary" :disabled="busy" @click="submitCancel">确认取消</button>
      </ModalFoot>
    </ModalShell>

    <!-- 新建配送单 -->
    <ModalShell v-if="dialog?.type === 'create'" :on-close="() => (dialog = null)">
      <ModalHead kicker="NEW DELIVERY" title="新建配送单" sub="仅配送中（status=4）订单可创建配送单" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">订单ID</span><input class="field" type="number" v-model.number="createForm.orderId" /></label>
          <label><span class="field-label">运力类型</span>
            <select class="field" v-model.number="createForm.deliveryType">
              <option :value="1">自营骑手</option>
              <option :value="2">第三方平台</option>
              <option :value="3">顾客自提</option>
            </select>
          </label>
          <label><span class="field-label">运力平台ID</span><input class="field" type="number" v-model.number="createForm.platformId" /></label>
          <label><span class="field-label">配送区域ID</span><input class="field" type="number" v-model.number="createForm.areaId" /></label>
          <label><span class="field-label">承诺送达</span><input class="field" type="datetime-local" v-model="createForm.promiseArriveTime" /></label>
          <label><span class="field-label">配送距离(km)</span><input class="field" type="number" step="0.01" v-model.number="createForm.distanceKm" /></label>
          <label><span class="field-label">运力成本(元)</span><input class="field" type="number" step="0.01" v-model.number="createForm.deliveryFee" /></label>
        </div>
        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">取消</button>
        <button class="btn btn-primary" :disabled="busy" @click="submitCreate">创建</button>
      </ModalFoot>
    </ModalShell>
  </OpsPage>
</template>