<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage from '@/components/OpsPage.vue'
import {
  confirmPickDiff,
  getOrder,
  getPickTask,
  listPickSubstitutes,
  listPickTasks,
  listPickTasksByOrder,
  reportPickShortage,
  startPickTask,
  submitPick,
  substitutePickShortage,
} from '@/api/biz/oms'
import { money } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'

/** 拣货任务视图（对齐后端 PickTaskVO 字段） */
interface PickTaskVo {
  id?: number
  taskNo: string
  orderId?: number
  storeId?: number
  pickerEmpId?: number
  checkerEmpId?: number
  waveNo?: string
  pickRoute?: string
  shortageFlag?: number
  shortageJson?: string
  reweighDiffAmount?: number
  needCustomerConfirm?: number
  startTime?: string
  finishTime?: string
  status: number
  createTime?: string
}

/** 订单明细行（对齐后端 OrderItemVO 关键字段，供拣货逐行填报） */
interface OrderLineVo {
  id: number
  lineNo?: number
  productNameSnap?: string
  skuCodeSnap?: string
  weighType?: number
  qty?: number
  estNetWeight?: number
  netWeight?: number
  tareWeight?: number
  unitPrice?: number
  payAmount?: number
}

interface SubstituteVo {
  subNo?: string
  taskNo?: string
  orderItemId?: number
  originalSkuId?: number
  replaceSkuId?: number
  qty?: number
  originalAmount?: number
  replaceUnitPrice?: number
  replaceAmount?: number
  diffAmount?: number
  settleType?: number
  settleStatus?: number
  settleRefNo?: string
  authorizeType?: number
  createTime?: string
}

interface LineInput {
  netWeight?: number
  tareWeight?: number
  shortage: boolean
  shortageRemark: string
  replaceSkuId?: number
  replaceUnitPrice?: number
  replaceQty?: number
}

const STATUS: Record<number, { label: string; cls: string }> = {
  0: { label: '待拣', cls: 'tag-amber' },
  1: { label: '拣货中', cls: 'tag-soft' },
  2: { label: '待顾客确认', cls: 'tag-amber' },
  3: { label: '已复核', cls: 'tag-green' },
  4: { label: '缺货挂起', cls: 'tag-red' },
}
const SEGS = [0, 1, 2, 3, 4]
const AUTH = [1, 2, 3]
const AUTH_LABEL: Record<number, string> = { 1: '线上授权', 2: '当面授权', 3: '客服代授权' }
const SETTLE: Record<number, string> = { 0: '无差额', 1: '差额退款', 2: '差额补收' }

const app = useAppStore()
const storeId = () => Number(app.currentStoreId) || 1
const empId = () => Number(app.employee.id) || 1
const fmt = (value?: string): string => (value ? value.replace('T', ' ').slice(0, 16) : '—')
const tagOf = (s: number) => STATUS[s] ?? { label: `状态 ${s}`, cls: 'tag-soft' }

const rows = ref<PickTaskVo[]>([])
const total = ref(0)
const page = ref(1)
const size = 10
const status = ref(0)
const loading = ref(false)
const busy = ref(false)
const error = ref('')
const formError = ref('')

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
    const data = await listPickTasks({ storeId: storeId(), status: status.value, page: page.value, size })
    const meta = listMeta(data)
    rows.value = meta.rows as unknown as PickTaskVo[]
    total.value = meta.total
  } catch (err) {
    error.value = (err as Error).message || '拣货任务加载失败'
    app.showToast(`拣货任务加载失败：${error.value}`, true)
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
    { label: '待拣', value: count(0), unit: '单', tone: 'warn' as const },
    { label: '拣货中', value: count(1), unit: '单' },
    { label: '待顾客确认', value: count(2), unit: '单', tone: 'warn' as const },
    { label: '缺货挂起', value: count(4), unit: '单', tone: 'red' as const },
  ]
})

/* 侧栏：按订单查拣货任务 */
const orderIdQuery = ref<number | undefined>(undefined)
const orderTasks = ref<PickTaskVo[]>([])
const orderTasksLoading = ref(false)
async function queryByOrder() {
  if (!orderIdQuery.value) {
    app.showToast('请输入订单ID', true)
    return
  }
  orderTasksLoading.value = true
  try {
    const data = await listPickTasksByOrder(orderIdQuery.value)
    orderTasks.value = (Array.isArray(data) ? data : listMeta(data).rows) as unknown as PickTaskVo[]
  } catch (err) {
    app.showToast(`按订单查询失败：${(err as Error).message}`, true)
  } finally {
    orderTasksLoading.value = false
  }
}

type Dialog =
  | { type: 'detail'; task: PickTaskVo }
  | { type: 'start'; task: PickTaskVo }
  | { type: 'submit'; task: PickTaskVo }
  | { type: 'shortage'; task: PickTaskVo }
  | { type: 'substitute'; task: PickTaskVo }
  | { type: 'confirmDiff'; task: PickTaskVo }
  | { type: 'substitutes'; task: PickTaskVo }
  | null

const dialog = ref<Dialog>(null)
const orderNoInput = ref('')
const orderItems = ref<OrderLineVo[]>([])
const lineInputs = ref<Record<number, LineInput>>({})
const authForm = ref({ authorizeType: 1, authorizeRef: '', remark: '' })
const shortageRemark = ref('')
const substitutes = ref<SubstituteVo[]>([])
const substitutesLoading = ref(false)

function emptyLine(): LineInput {
  return { netWeight: undefined, tareWeight: undefined, shortage: false, shortageRemark: '', replaceSkuId: undefined, replaceUnitPrice: undefined, replaceQty: undefined }
}

function resetOrder() {
  orderNoInput.value = ''
  orderItems.value = []
  lineInputs.value = {}
  shortageRemark.value = ''
  authForm.value = { authorizeType: 1, authorizeRef: '', remark: '' }
}

type DialogType = 'detail' | 'start' | 'submit' | 'shortage' | 'substitute' | 'confirmDiff' | 'substitutes'

function openTask(type: DialogType, task: PickTaskVo) {
  resetOrder()
  formError.value = ''
  dialog.value = { type, task } as Dialog
}

async function loadOrderItems() {
  const no = orderNoInput.value.trim()
  if (!no) {
    formError.value = '请填写订单号'
    return
  }
  busy.value = true
  formError.value = ''
  try {
    const vo = (await getOrder(no)) as { id?: number; items?: OrderLineVo[] }
    const items = Array.isArray(vo?.items) ? vo.items : []
    orderItems.value = items
    const map: Record<number, LineInput> = {}
    for (const it of items) {
      map[it.id] = {
        ...emptyLine(),
        netWeight: it.weighType === 1 ? Number(it.netWeight ?? it.estNetWeight ?? 0) : undefined,
        tareWeight: Number(it.tareWeight ?? 0),
        replaceQty: it.weighType === 1 ? Number(it.netWeight ?? it.estNetWeight ?? 0) : Number(it.qty ?? 0),
      }
    }
    lineInputs.value = map
    if (!items.length) formError.value = '该订单无明细行'
  } catch (err) {
    formError.value = (err as Error).message || '订单明细加载失败'
    app.showToast(formError.value, true)
  } finally {
    busy.value = false
  }
}

async function run(task: () => Promise<unknown>, okMessage: string) {
  busy.value = true
  formError.value = ''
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

function doStart() {
  if (dialog.value?.type !== 'start') return
  const no = dialog.value.task.taskNo
  void run(() => startPickTask(no, { pickerEmpId: empId() }), `${no} 已开始拣货`)
}

function doConfirmDiff() {
  if (dialog.value?.type !== 'confirmDiff') return
  const no = dialog.value.task.taskNo
  void run(() => confirmPickDiff(no), `${no} 顾客已确认补差，转已复核`)
}

function doSubmit() {
  if (dialog.value?.type !== 'submit') return
  if (!orderItems.value.length) {
    formError.value = '请先加载订单明细'
    return
  }
  const no = dialog.value.task.taskNo
  const lines = orderItems.value.map((it) => {
    const s = lineInputs.value[it.id] ?? emptyLine()
    return {
      orderItemId: it.id,
      netWeight: s.netWeight,
      tareWeight: s.tareWeight,
      shortage: s.shortage,
      shortageRemark: s.shortageRemark || undefined,
    }
  })
  void run(
    () => submitPick(no, { pickerEmpId: empId(), checkerEmpId: empId(), lines }),
    `${no} 拣货已提交`,
  )
}

function doShortage() {
  if (dialog.value?.type !== 'shortage') return
  if (!orderItems.value.length) {
    formError.value = '请先加载订单明细'
    return
  }
  const lines = orderItems.value
    .filter((it) => lineInputs.value[it.id]?.shortage)
    .map((it) => ({ orderItemId: it.id, shortageRemark: lineInputs.value[it.id]?.shortageRemark || '' }))
  if (!lines.length) {
    formError.value = '请至少勾选一行缺货'
    return
  }
  const no = dialog.value.task.taskNo
  void run(
    () => reportPickShortage(no, { remark: shortageRemark.value || undefined, lines }),
    `${no} 缺货已上报`,
  )
}

function doSubstitute() {
  if (dialog.value?.type !== 'substitute') return
  const lines = orderItems.value
    .filter((it) => Number(lineInputs.value[it.id]?.replaceSkuId) > 0)
    .map((it) => {
      const s = lineInputs.value[it.id]
      return {
        orderItemId: it.id,
        replaceSkuId: Number(s?.replaceSkuId),
        replaceUnitPrice: Number(s?.replaceUnitPrice ?? 0),
        replaceQty: s?.replaceQty != null ? Number(s.replaceQty) : undefined,
      }
    })
  if (!lines.length) {
    formError.value = '请至少填写一行替换 SKU 与单价'
    return
  }
  const no = dialog.value.task.taskNo
  void run(
    () =>
      substitutePickShortage(no, {
        authorizeType: authForm.value.authorizeType,
        authorizeRef: authForm.value.authorizeRef.trim() || undefined,
        remark: authForm.value.remark.trim() || undefined,
        lines,
      }),
    `${no} 缺货替换已提交`,
  )
}

async function openSubstitutes(task: PickTaskVo) {
  dialog.value = { type: 'substitutes', task }
  substitutes.value = []
  substitutesLoading.value = true
  try {
    const data = await listPickSubstitutes(task.taskNo)
    substitutes.value = (Array.isArray(data) ? data : listMeta(data).rows) as unknown as SubstituteVo[]
  } catch (err) {
    app.showToast(`替换记录加载失败：${(err as Error).message}`, true)
  } finally {
    substitutesLoading.value = false
  }
}

async function refreshDetail(task: PickTaskVo) {
  try {
    const vo = (await getPickTask(task.taskNo)) as PickTaskVo
    dialog.value = { type: 'detail', task: { ...task, ...vo } }
  } catch (err) {
    app.showToast(`详情加载失败：${(err as Error).message}`, true)
  }
}
</script>

<template>
  <OpsPage
    eyebrow="PICKING · 拣货 / 复核 / 缺货处理"
    title="拣货任务。"
    description="按状态推进拣货：待拣→开始→提交（复秤补差/缺货挂起）→顾客确认→已复核；缺货行做上报与等价替换，差额自动结算。"
    :stats="stats"
  >
    <template #date><span>当前门店</span><b>{{ storeId() }} 号店</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
    </template>
    <template #side>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>02</em>按订单查任务</div><div class="panel-sub">GET /pick-tasks/order/{orderId}</div></div></div>
        <div class="panel-body">
          <label class="field-label">订单ID</label>
          <div class="code-verify">
            <input class="field" type="number" v-model.number="orderIdQuery" placeholder="例如 1" />
            <button class="btn btn-primary" :disabled="orderTasksLoading" @click="queryByOrder">查询</button>
          </div>
          <div v-if="orderTasks.length" class="ops-list">
            <div v-for="t in orderTasks" :key="t.taskNo" class="ops-list-row">
              <b>{{ t.taskNo }}</b>
              <span :class="`tag ${tagOf(t.status).cls}`">{{ tagOf(t.status).label }}</span>
            </div>
          </div>
          <div v-else class="notice soft"><Icon name="i-info" /><span>输入订单ID查询该订单的全部拣货任务。</span></div>
        </div>
      </section>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head">
        <div><div class="panel-title"><em>01</em>拣货任务</div><div class="panel-sub">状态由后端流转，前端只展示可用操作</div></div>
      </div>

      <div class="filter-row">
        <div class="seg">
          <button v-for="s in SEGS" :key="s" :class="status === s ? 'on' : ''" @click="setStatus(s)">
            {{ STATUS[s].label }}
          </button>
        </div>
        <div class="filter-tools"><span class="sub" style="margin-top: 0">共 {{ total }} 条</span></div>
      </div>

      <div class="notice amber" v-if="error"><Icon name="i-warn" /><span>{{ error }}</span></div>

      <div class="table-wrap">
        <table class="data-table dense" style="min-width: 1080px">
          <thead>
            <tr>
              <th>任务号</th>
              <th>订单</th>
              <th>拣货员 / 复核员</th>
              <th>波次 / 路径</th>
              <th>补差金额</th>
              <th>创建时间</th>
              <th>状态</th>
              <th style="text-align: right">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading">
              <td colspan="8"><div class="table-empty">加载中…</div></td>
            </tr>
            <template v-else-if="rows.length">
              <tr v-for="row in rows" :key="row.taskNo">
                <td><span class="num">{{ row.taskNo }}</span></td>
                <td><span class="num">#{{ row.orderId }}</span></td>
                <td>{{ row.pickerEmpId ?? '—' }}<span class="sub">复核 {{ row.checkerEmpId ?? '—' }}</span></td>
                <td>{{ row.waveNo || '—' }}<span class="sub">{{ row.pickRoute || '—' }}</span></td>
                <td><span class="num">¥{{ money(row.reweighDiffAmount) }}</span></td>
                <td><span class="num" style="font-size: 9.5px">{{ fmt(row.createTime) }}</span></td>
                <td>
                  <span :class="`tag ${tagOf(row.status).cls}`">{{ tagOf(row.status).label }}</span>
                  <span v-if="row.shortageFlag === 1" class="sub">含缺货</span>
                </td>
                <td>
                  <div class="row-actions">
                    <button class="action-link" @click="openTask('detail', row); refreshDetail(row)">详情</button>
                    <button v-if="row.status === 0" class="action-link" @click="openTask('start', row)">开始拣货</button>
                    <button v-if="row.status === 1" class="action-link" @click="openTask('submit', row)">提交拣货</button>
                    <button v-if="row.status === 2" class="action-link" @click="openTask('confirmDiff', row)">顾客确认补差</button>
                    <button v-if="row.status === 1 || row.status === 4" class="action-link" @click="openTask('shortage', row)">缺货上报</button>
                    <button v-if="row.status === 4" class="action-link" @click="openTask('substitute', row)">缺货替换</button>
                    <button class="action-link" @click="openSubstitutes(row)">替换记录</button>
                  </div>
                </td>
              </tr>
            </template>
            <tr v-else>
              <td colspan="8"><div class="table-empty">当前状态暂无拣货任务</div></td>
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
      <ModalHead kicker="PICK TASK DETAIL" :title="dialog.task.taskNo" :sub="`订单 #${dialog.task.orderId}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">状态</span><input class="field" readonly :value="tagOf(dialog.task.status).label" /></label>
          <label><span class="field-label">拣货员</span><input class="field" readonly :value="String(dialog.task.pickerEmpId ?? '—')" /></label>
          <label><span class="field-label">复核员</span><input class="field" readonly :value="String(dialog.task.checkerEmpId ?? '—')" /></label>
          <label><span class="field-label">波次号</span><input class="field" readonly :value="dialog.task.waveNo || '—'" /></label>
          <label><span class="field-label">拣货路径</span><input class="field" readonly :value="dialog.task.pickRoute || '—'" /></label>
          <label><span class="field-label">补差金额</span><input class="field" readonly :value="`¥${money(dialog.task.reweighDiffAmount)}`" /></label>
          <label><span class="field-label">开始时间</span><input class="field" readonly :value="fmt(dialog.task.startTime)" /></label>
          <label><span class="field-label">完成时间</span><input class="field" readonly :value="fmt(dialog.task.finishTime)" /></label>
          <label><span class="field-label">需顾客确认</span><input class="field" readonly :value="dialog.task.needCustomerConfirm === 1 ? '是' : '否'" /></label>
          <label class="full"><span class="field-label">缺货明细(JSON)</span><input class="field" readonly :value="dialog.task.shortageJson || '—'" /></label>
        </div>
      </div>
      <ModalFoot><button class="btn btn-primary" @click="dialog = null">关闭</button></ModalFoot>
    </ModalShell>

    <!-- 开始拣货 -->
    <ModalShell v-if="dialog?.type === 'start'" :on-close="() => (dialog = null)" width="min(440px,100%)">
      <ModalHead kicker="START PICK" title="开始拣货？" :sub="`任务 ${dialog.task.taskNo}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="notice soft"><Icon name="i-info" /><span>开始后任务进入拣货中，订单同步为拣货中。</span></div>
        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">再想想</button>
        <button class="btn btn-primary" :disabled="busy" @click="doStart">确认开始</button>
      </ModalFoot>
    </ModalShell>

    <!-- 顾客确认补差 -->
    <ModalShell v-if="dialog?.type === 'confirmDiff'" :on-close="() => (dialog = null)" width="min(440px,100%)">
      <ModalHead kicker="CONFIRM DIFF" title="顾客确认补差？" :sub="`任务 ${dialog.task.taskNo}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="notice amber"><Icon name="i-warn" /><span>确认后订单按多退少不补完成拣货复核。</span></div>
        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">再想想</button>
        <button class="btn btn-primary" :disabled="busy" @click="doConfirmDiff">确认</button>
      </ModalFoot>
    </ModalShell>

    <!-- 提交 / 缺货上报 / 缺货替换：共用订单明细加载 -->
    <ModalShell
      v-if="dialog?.type === 'submit' || dialog?.type === 'shortage' || dialog?.type === 'substitute'"
      :on-close="() => (dialog = null)"
      width="min(760px,100%)"
    >
      <ModalHead
        :kicker="dialog.type === 'submit' ? 'SUBMIT PICK' : dialog.type === 'shortage' ? 'REPORT SHORTAGE' : 'SUBSTITUTE'"
        :title="dialog.type === 'submit' ? '提交拣货结果' : dialog.type === 'shortage' ? '缺货上报' : '缺货等价替换'"
        :sub="`任务 ${dialog.task.taskNo} · 订单 #${dialog.task.orderId}`"
        :on-close="() => (dialog = null)"
      />
      <div class="modal-body">
        <div class="filter-row">
          <div class="search-field" style="width: 320px">
            <Icon name="i-search" />
            <input class="field" v-model="orderNoInput" placeholder="输入订单号加载明细，例如 O20261201001" />
          </div>
          <button class="btn btn-ghost" :disabled="busy" @click="loadOrderItems">加载明细</button>
        </div>
        <div class="notice soft"><Icon name="i-info" /><span>拣货任务 VO 不含明细行，需按订单号拉取订单明细获取 orderItemId。</span></div>

        <div class="table-wrap" v-if="orderItems.length">
          <table class="data-table dense">
            <thead>
              <tr>
                <th>行</th>
                <th>商品</th>
                <th>计量</th>
                <th>预估/下单量</th>
                <template v-if="dialog.type === 'submit'">
                  <th>实称净重(kg)</th>
                  <th>皮重(kg)</th>
                  <th>缺货</th>
                </template>
                <template v-else-if="dialog.type === 'shortage'">
                  <th>缺货</th>
                  <th>缺货说明</th>
                </template>
                <template v-else>
                  <th>替换SKU</th>
                  <th>替换单价</th>
                  <th>替换数量</th>
                </template>
              </tr>
            </thead>
            <tbody>
              <tr v-for="it in orderItems" :key="it.id">
                <td>{{ it.lineNo ?? it.id }}</td>
                <td>{{ it.productNameSnap || `SKU ${it.id}` }}<span class="sub">{{ it.skuCodeSnap || '' }}</span></td>
                <td>{{ it.weighType === 1 ? '散称' : '计件' }}</td>
                <td>{{ it.weighType === 1 ? `${money(it.estNetWeight ?? it.qty)} kg` : `×${it.qty ?? 0}` }}</td>
                <template v-if="dialog.type === 'submit'">
                  <td><input class="field" type="number" step="0.001" v-model.number="lineInputs[it.id].netWeight" /></td>
                  <td><input class="field" type="number" step="0.001" v-model.number="lineInputs[it.id].tareWeight" /></td>
                  <td><input type="checkbox" v-model="lineInputs[it.id].shortage" /></td>
                </template>
                <template v-else-if="dialog.type === 'shortage'">
                  <td><input type="checkbox" v-model="lineInputs[it.id].shortage" /></td>
                  <td><input class="field" v-model="lineInputs[it.id].shortageRemark" /></td>
                </template>
                <template v-else>
                  <td><input class="field" type="number" v-model.number="lineInputs[it.id].replaceSkuId" /></td>
                  <td><input class="field" type="number" step="0.01" v-model.number="lineInputs[it.id].replaceUnitPrice" /></td>
                  <td><input class="field" type="number" step="0.001" v-model.number="lineInputs[it.id].replaceQty" /></td>
                </template>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="form-grid" v-if="dialog.type === 'substitute'">
          <label><span class="field-label">授权方式</span>
            <select class="field" v-model.number="authForm.authorizeType">
              <option v-for="a in AUTH" :key="a" :value="a">{{ AUTH_LABEL[a] }}</option>
            </select>
          </label>
          <label><span class="field-label">授权凭证</span><input class="field" v-model="authForm.authorizeRef" /></label>
          <label class="full"><span class="field-label">备注</span><input class="field" v-model="authForm.remark" /></label>
        </div>

        <label v-if="dialog.type === 'shortage'" class="full" style="display: block">
          <span class="field-label">整体备注</span>
          <input class="field" v-model="shortageRemark" />
        </label>

        <span v-if="formError" class="field-err">{{ formError }}</span>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="dialog = null">取消</button>
        <button v-if="dialog.type === 'submit'" class="btn btn-primary" :disabled="busy" @click="doSubmit">提交拣货</button>
        <button v-else-if="dialog.type === 'shortage'" class="btn btn-primary" :disabled="busy" @click="doShortage">上报缺货</button>
        <button v-else class="btn btn-primary" :disabled="busy" @click="doSubstitute">提交替换</button>
      </ModalFoot>
    </ModalShell>

    <!-- 替换记录 -->
    <ModalShell v-if="dialog?.type === 'substitutes'" :on-close="() => (dialog = null)" width="min(760px,100%)">
      <ModalHead kicker="SUBSTITUTES" title="缺货替换记录" :sub="`任务 ${dialog.task.taskNo}`" :on-close="() => (dialog = null)" />
      <div class="modal-body">
        <div class="table-wrap">
          <table class="data-table dense">
            <thead>
              <tr><th>替换单号</th><th>明细行</th><th>原/替换SKU</th><th>原金额</th><th>替换金额</th><th>差额</th><th>结算</th></tr>
            </thead>
            <tbody>
              <tr v-if="substitutesLoading"><td colspan="7"><div class="table-empty">加载中…</div></td></tr>
              <template v-else-if="substitutes.length">
                <tr v-for="s in substitutes" :key="s.subNo">
                  <td><span class="num" style="font-size: 9.5px">{{ s.subNo }}</span></td>
                  <td>{{ s.orderItemId }}</td>
                  <td>{{ s.originalSkuId }} → {{ s.replaceSkuId }}</td>
                  <td>¥{{ money(s.originalAmount) }}</td>
                  <td>¥{{ money(s.replaceAmount) }}</td>
                  <td><span class="num">¥{{ money(s.diffAmount) }}</span></td>
                  <td>
                    <span class="tag tag-soft">{{ SETTLE[s.settleType ?? 0] }}</span>
                    <span class="sub">{{ s.settleRefNo || '' }}</span>
                  </td>
                </tr>
              </template>
              <tr v-else><td colspan="7"><div class="table-empty">暂无替换记录</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
      <ModalFoot><button class="btn btn-primary" @click="dialog = null">关闭</button></ModalFoot>
    </ModalShell>
  </OpsPage>
</template>