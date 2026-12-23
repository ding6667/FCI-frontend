<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalHead, ModalFoot } from '@/components/ModalShell.vue'
import {
  listShiftHandovers, getShiftHandover, createShiftHandover, confirmShiftHandover,
  listCounterShifts, createCounterShift,
  listCashierShifts, openCashierShift, closeCashierShift,
} from '@/api/biz/store'
import { useAppStore } from '@/store/useAppStore'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
const listOf = (v: unknown): Rec[] => {
  if (Array.isArray(v)) return v as Rec[]
  const r = asRecord(v)
  for (const k of ['records', 'list', 'rows', 'content']) if (Array.isArray(r[k])) return r[k] as Rec[]
  return []
}
const num = (v: unknown, d = 0) => {
  const n = Number(v)
  return Number.isFinite(n) ? n : d
}
const str = (v: unknown, d = '—') => (v === null || v === undefined || v === '' ? d : String(v))
const numOrUndef = (v: unknown) => (v === '' || v === null || v === undefined ? undefined : Number(v))
const money = (v: unknown) => Number(v || 0).toFixed(2)

const DEFAULT_DATE = '2026-12-01'
const store = useAppStore()
const storeId = () => Number(store.currentStoreId) || 1
const empId = () => Number(store.employee.id) || undefined

const HANDOVER_STATUS: Record<number, string> = { 0: '待交接', 1: '已交接', 2: '差异待核' }
const handoverTone = (s: number) => (s === 1 ? 'tag-green' : s === 2 ? 'tag-red' : 'tag-amber')
const SHIFT_STATUS: Record<number, string> = { 0: '排定', 1: '出勤', 2: '换班', 3: '缺勤' }
const shiftTone = (s: number) => (s === 1 ? 'tag-green' : s === 2 ? 'tag-amber' : s === 3 ? 'tag-red' : '')

const tab = ref<'handover' | 'counter' | 'cashier'>('handover')
const loading = ref(false)

/* ───────── 交接班 ───────── */
const handovers = ref<Rec[]>([])
const handoverTotal = ref(0)
const hFilter = reactive({ shiftDate: DEFAULT_DATE, status: '', counterId: '1' })
const hPaging = reactive({ current: 1, size: 20 })

const loadHandovers = async () => {
  loading.value = true
  try {
    const data = await listShiftHandovers({
      storeId: storeId(),
      counterId: numOrUndef(hFilter.counterId),
      shiftDate: hFilter.shiftDate || undefined,
      status: hFilter.status === '' ? undefined : Number(hFilter.status),
      current: hPaging.current,
      size: hPaging.size,
    })
    handovers.value = listOf(data)
    handoverTotal.value = num(asRecord(data).total, handovers.value.length)
  } catch (e) {
    handovers.value = []
    handoverTotal.value = 0
    store.showToast(`交接班列表加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}

const handoverStats = computed(() => ({
  total: handoverTotal.value,
  pending: handovers.value.filter((r) => num(r.status) === 0).length,
  done: handovers.value.filter((r) => num(r.status) === 1).length,
  diff: handovers.value.filter((r) => num(r.status) === 2).length,
}))

/* 新增交接班 */
const showCreate = ref(false)
const cForm = reactive<Rec>({})
const openCreate = () => {
  Object.assign(cForm, {
    counterId: '1', shiftDate: DEFAULT_DATE, shiftTime: '早班',
    fromEmpId: empId() ?? '', toEmpId: '', handoverCash: 0, saleAmount: 0,
    cashAmount: 0, diffAmount: 0, ticketNoList: '',
  })
  showCreate.value = true
}
const submitting = ref(false)
const submitCreate = async () => {
  if (!str(cForm.shiftDate, '') || !str(cForm.shiftTime, '') || !numOrUndef(cForm.fromEmpId) || !numOrUndef(cForm.toEmpId)) {
    store.showToast('班次日期 / 时段 / 交班人 / 接班人为必填', true)
    return
  }
  submitting.value = true
  try {
    await createShiftHandover({
      storeId: storeId(),
      counterId: Number(cForm.counterId) || 1,
      shiftDate: cForm.shiftDate,
      shiftTime: cForm.shiftTime,
      fromEmpId: Number(cForm.fromEmpId),
      toEmpId: Number(cForm.toEmpId),
      handoverCash: Number(cForm.handoverCash) || 0,
      saleAmount: Number(cForm.saleAmount) || 0,
      cashAmount: Number(cForm.cashAmount) || 0,
      diffAmount: Number(cForm.diffAmount) || 0,
      ticketNoList: cForm.ticketNoList || '',
    })
    showCreate.value = false
    store.showToast('交接班已登记')
    await loadHandovers()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* 确认交接班（仅待交接 status=0 可确认） */
const confirming = ref<Rec | null>(null)
const cfForm = reactive<Rec>({})
const openConfirm = (row: Rec) => {
  Object.assign(cfForm, {
    toEmpId: num(row.toEmpId) || empId() || '',
    handoverCash: num(row.handoverCash),
    saleAmount: num(row.saleAmount),
    cashAmount: num(row.cashAmount),
    diffAmount: num(row.diffAmount),
    checkerEmpId: empId() ?? '',
    ticketNoList: str(row.ticketNoList, ''),
  })
  confirming.value = row
}
const submitConfirm = async () => {
  if (!confirming.value) return
  submitting.value = true
  try {
    await confirmShiftHandover(str(confirming.value.id, ''), {
      toEmpId: numOrUndef(cfForm.toEmpId),
      handoverCash: Number(cfForm.handoverCash) || 0,
      saleAmount: Number(cfForm.saleAmount) || 0,
      cashAmount: Number(cfForm.cashAmount) || 0,
      diffAmount: Number(cfForm.diffAmount) || 0,
      checkerEmpId: numOrUndef(cfForm.checkerEmpId),
      ticketNoList: cfForm.ticketNoList || '',
    })
    confirming.value = null
    store.showToast('交接班已确认')
    await loadHandovers()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* 交接班详情 */
const detail = ref<Rec | null>(null)
const openDetail = async (row: Rec) => {
  try {
    detail.value = asRecord(await getShiftHandover(str(row.id, '')))
  } catch (e) {
    store.showToast(`交接班详情加载失败：${(e as Error).message}`, true)
  }
}

/* ───────── 收银班次 ───────── */
const counterShifts = ref<Rec[]>([])
const counterTotal = ref(0)
const cFilter = reactive({ shiftDate: DEFAULT_DATE, shiftTime: '' })
const cPage = reactive({ current: 1, size: 20 })
const loadCounterShifts = async () => {
  loading.value = true
  try {
    const data = await listCounterShifts({
      storeId: storeId(),
      shiftDate: cFilter.shiftDate || undefined,
      shiftTime: cFilter.shiftTime || undefined,
      current: cPage.current,
      size: cPage.size,
    })
    counterShifts.value = listOf(data)
    counterTotal.value = num(asRecord(data).total, counterShifts.value.length)
  } catch (e) {
    counterShifts.value = []
    counterTotal.value = 0
    store.showToast(`收银班次加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}
const showCounterForm = ref(false)
const csForm = reactive<Rec>({})
const openCounterForm = () => {
  Object.assign(csForm, {
    counterId: '1', shiftDate: DEFAULT_DATE, shiftTime: '晚班',
    cashierEmpId: empId() ?? '', scheduledBy: empId() ?? '',
  })
  showCounterForm.value = true
}
const submitCounter = async () => {
  if (!numOrUndef(csForm.cashierEmpId) || !str(csForm.shiftDate, '') || !str(csForm.shiftTime, '')) {
    store.showToast('排班日期 / 时段 / 收银员为必填', true)
    return
  }
  submitting.value = true
  try {
    await createCounterShift({
      counterId: Number(csForm.counterId) || 1,
      storeId: storeId(),
      shiftDate: csForm.shiftDate,
      shiftTime: csForm.shiftTime,
      cashierEmpId: Number(csForm.cashierEmpId),
      scheduledBy: numOrUndef(csForm.scheduledBy),
    })
    showCounterForm.value = false
    store.showToast('收银班次已排定')
    await loadCounterShifts()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* ───────── 收银员排班明细 ───────── */
const cashierShifts = ref<Rec[]>([])
const cashierTotal = ref(0)
const kFilter = reactive({ shiftDate: DEFAULT_DATE, shiftTime: '' })
const kPage = reactive({ current: 1, size: 20 })
const loadCashierShifts = async () => {
  loading.value = true
  try {
    const data = await listCashierShifts({
      storeId: storeId(),
      shiftDate: kFilter.shiftDate || undefined,
      shiftTime: kFilter.shiftTime || undefined,
      current: kPage.current,
      size: kPage.size,
    })
    cashierShifts.value = listOf(data)
    cashierTotal.value = num(asRecord(data).total, cashierShifts.value.length)
  } catch (e) {
    cashierShifts.value = []
    cashierTotal.value = 0
    store.showToast(`收银员排班加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}
const showOpenForm = ref(false)
const opForm = reactive<Rec>({})
const openOpenForm = () => {
  Object.assign(opForm, {
    counterId: '1', shiftDate: DEFAULT_DATE, shiftTime: '早班',
    cashierEmpId: empId() ?? '', shiftStart: '', startCash: 500, remark: '',
  })
  showOpenForm.value = true
}
const submitOpen = async () => {
  if (!numOrUndef(opForm.cashierEmpId) || !str(opForm.shiftDate, '') || !str(opForm.shiftTime, '')) {
    store.showToast('收银员 / 班次日期 / 时段为必填', true)
    return
  }
  submitting.value = true
  try {
    await openCashierShift({
      cashierEmpId: Number(opForm.cashierEmpId),
      counterId: Number(opForm.counterId) || 1,
      shiftDate: opForm.shiftDate,
      shiftTime: opForm.shiftTime,
      shiftStart: opForm.shiftStart || undefined,
      startCash: Number(opForm.startCash) || 0,
      remark: opForm.remark || undefined,
    })
    showOpenForm.value = false
    store.showToast('收银员已开班')
    await loadCashierShifts()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}
const closing = ref<Rec | null>(null)
const clForm = reactive<Rec>({ shiftEnd: '', remark: '' })
const openClose = (row: Rec) => {
  Object.assign(clForm, { shiftEnd: '', remark: str(row.remark, '') })
  closing.value = row
}
const submitClose = async () => {
  if (!closing.value) return
  submitting.value = true
  try {
    await closeCashierShift(str(closing.value.id, ''), {
      shiftEnd: clForm.shiftEnd || undefined,
      remark: clForm.remark || undefined,
    })
    closing.value = null
    store.showToast('收银员已离岗')
    await loadCashierShifts()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

const switchTab = (next: 'handover' | 'counter' | 'cashier') => {
  tab.value = next
  if (next === 'handover') void loadHandovers()
  else if (next === 'counter') void loadCounterShifts()
  else void loadCashierShifts()
}

onMounted(() => {
  void loadHandovers()
})
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">STORE · 班次交接</p>
        <h1 class="page-title">班次交接</h1>
        <p class="page-desc">交接班登记与确认、收银台班次排定、收银员开班离岗；差异交接进入差异待核。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="switchTab(tab)"><Icon name="i-refresh" />刷新</button>
        <button v-if="tab === 'handover'" class="btn btn-primary" @click="openCreate"><Icon name="i-plus" />登记交接班</button>
        <button v-if="tab === 'counter'" class="btn btn-primary" @click="openCounterForm"><Icon name="i-plus" />排定班次</button>
        <button v-if="tab === 'cashier'" class="btn btn-primary" @click="openOpenForm"><Icon name="i-plus" />收银员开班</button>
      </div>
    </div>

    <div class="stock-stat-grid">
      <div class="stock-stat">
        <div class="ss-icon"><Icon name="i-shield" /></div>
        <div><b>{{ handoverStats.total }}</b><span>交接班记录</span></div>
      </div>
      <div class="stock-stat amber">
        <div class="ss-icon"><Icon name="i-clock" /></div>
        <div><b>{{ handoverStats.pending }}</b><span>待交接</span></div>
      </div>
      <div class="stock-stat">
        <div class="ss-icon"><Icon name="i-check" /></div>
        <div><b>{{ handoverStats.done }}</b><span>已交接</span></div>
      </div>
      <div class="stock-stat red">
        <div class="ss-icon"><Icon name="i-warn" /></div>
        <div><b>{{ handoverStats.diff }}</b><span>差异待核</span></div>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button :class="['filter-chip', tab === 'handover' ? 'active' : '']" @click="switchTab('handover')">交接班</button>
        <button :class="['filter-chip', tab === 'counter' ? 'active' : '']" @click="switchTab('counter')">收银班次</button>
        <button :class="['filter-chip', tab === 'cashier' ? 'active' : '']" @click="switchTab('cashier')">收银员排班</button>
      </div>
    </div>

    <!-- 交接班 -->
    <div v-if="tab === 'handover'" class="table-wrap">
      <div class="filter-row" style="padding: 10px 12px 0">
        <div class="filter-tools">
          <input class="field" type="date" style="width: 150px" v-model="hFilter.shiftDate" />
          <input class="field" style="width: 110px" placeholder="收银台ID" v-model="hFilter.counterId" />
          <select class="field" style="width: 130px" v-model="hFilter.status">
            <option value="">全部状态</option>
            <option value="0">待交接</option>
            <option value="1">已交接</option>
            <option value="2">差异待核</option>
          </select>
          <button class="btn btn-ghost btn-sm" @click="hPaging.current = 1; loadHandovers()">筛选</button>
        </div>
      </div>
      <table class="data-table">
        <thead>
          <tr>
            <th>班次日期 / 时段</th>
            <th>收银台</th>
            <th>交班 → 接班</th>
            <th>交接现金</th>
            <th>销售额</th>
            <th>差异</th>
            <th>状态</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="handovers.length">
            <tr v-for="row in handovers" :key="str(row.id, '')">
              <td>
                <div>{{ str(row.shiftDate) }}</div>
                <span class="sub">{{ str(row.shiftTime) }}</span>
              </td>
              <td>#{{ str(row.counterId) }}</td>
              <td>{{ str(row.fromEmpId) }} → {{ str(row.toEmpId) }}</td>
              <td class="num">¥{{ money(row.handoverCash) }}</td>
              <td class="num">¥{{ money(row.saleAmount) }}</td>
              <td>
                <span :class="num(row.diffAmount) === 0 ? 'num' : 'num qty-low'">¥{{ money(row.diffAmount) }}</span>
              </td>
              <td><span :class="['tag', handoverTone(num(row.status))]">{{ HANDOVER_STATUS[num(row.status)] ?? num(row.status) }}</span></td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="openDetail(row)">详情</button>
                  <button v-if="num(row.status) === 0" class="action-link" @click="openConfirm(row)">确认</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="8"><div class="table-empty">{{ loading ? '加载中…' : '暂无交接班记录' }}</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ handoverTotal }}</b> 条 · 第 {{ hPaging.current }} 页</span>
        <span style="display: inline-flex; gap: 8px">
          <button
            class="btn btn-ghost btn-sm"
            :disabled="hPaging.current <= 1 || loading"
            @click="hPaging.current -= 1; loadHandovers()"
          >上一页</button>
          <button
            class="btn btn-ghost btn-sm"
            :disabled="handovers.length < hPaging.size || loading"
            @click="hPaging.current += 1; loadHandovers()"
          >下一页</button>
        </span>
      </div>
    </div>

    <!-- 收银班次 -->
    <div v-if="tab === 'counter'" class="table-wrap">
      <div class="filter-row" style="padding: 10px 12px 0">
        <div class="filter-tools">
          <input class="field" type="date" style="width: 150px" v-model="cFilter.shiftDate" />
          <select class="field" style="width: 130px" v-model="cFilter.shiftTime">
            <option value="">全部时段</option>
            <option value="早班">早班</option>
            <option value="中班">中班</option>
            <option value="晚班">晚班</option>
          </select>
          <button class="btn btn-ghost btn-sm" @click="cPage.current = 1; loadCounterShifts()">筛选</button>
        </div>
      </div>
      <table class="data-table">
        <thead>
          <tr>
            <th>班次日期</th>
            <th>时段</th>
            <th>收银台</th>
            <th>负责人（员工ID）</th>
            <th>排班人</th>
            <th>状态</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="counterShifts.length">
            <tr v-for="row in counterShifts" :key="str(row.id, '')">
              <td>{{ str(row.shiftDate) }}</td>
              <td>{{ str(row.shiftTime) }}</td>
              <td>#{{ str(row.counterId) }}</td>
              <td>{{ str(row.cashierEmpId) }}</td>
              <td>{{ str(row.scheduledBy) }}</td>
              <td><span :class="['tag', shiftTone(num(row.status))]">{{ SHIFT_STATUS[num(row.status)] ?? num(row.status) }}</span></td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="6"><div class="table-empty">{{ loading ? '加载中…' : '暂无收银班次' }}</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ counterTotal }}</b> 条 · 第 {{ cPage.current }} 页</span>
        <span style="display: inline-flex; gap: 8px">
          <button
            class="btn btn-ghost btn-sm"
            :disabled="cPage.current <= 1 || loading"
            @click="cPage.current -= 1; loadCounterShifts()"
          >上一页</button>
          <button
            class="btn btn-ghost btn-sm"
            :disabled="counterShifts.length < cPage.size || loading"
            @click="cPage.current += 1; loadCounterShifts()"
          >下一页</button>
        </span>
      </div>
    </div>

    <!-- 收银员排班 -->
    <div v-if="tab === 'cashier'" class="table-wrap">
      <div class="filter-row" style="padding: 10px 12px 0">
        <div class="filter-tools">
          <input class="field" type="date" style="width: 150px" v-model="kFilter.shiftDate" />
          <select class="field" style="width: 130px" v-model="kFilter.shiftTime">
            <option value="">全部时段</option>
            <option value="早班">早班</option>
            <option value="中班">中班</option>
            <option value="晚班">晚班</option>
          </select>
          <button class="btn btn-ghost btn-sm" @click="kPage.current = 1; loadCashierShifts()">筛选</button>
        </div>
      </div>
      <table class="data-table">
        <thead>
          <tr>
            <th>收银员</th>
            <th>收银台</th>
            <th>班次日期 / 时段</th>
            <th>上岗时间</th>
            <th>离岗时间</th>
            <th>备用金</th>
            <th>备注</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="cashierShifts.length">
            <tr v-for="row in cashierShifts" :key="str(row.id, '')">
              <td>{{ str(row.cashierEmpId) }}</td>
              <td>#{{ str(row.counterId) }}</td>
              <td>
                <div>{{ str(row.shiftDate) }}</div>
                <span class="sub">{{ str(row.shiftTime) }}</span>
              </td>
              <td>{{ str(row.shiftStart) }}</td>
              <td>{{ str(row.shiftEnd, '未离岗') }}</td>
              <td class="num">¥{{ money(row.startCash) }}</td>
              <td>{{ str(row.remark) }}</td>
              <td>
                <div class="row-actions">
                  <button v-if="!row.shiftEnd" class="action-link" @click="openClose(row)">离岗</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="8"><div class="table-empty">{{ loading ? '加载中…' : '暂无收银员排班' }}</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ cashierTotal }}</b> 条 · 第 {{ kPage.current }} 页</span>
        <span style="display: inline-flex; gap: 8px">
          <button
            class="btn btn-ghost btn-sm"
            :disabled="kPage.current <= 1 || loading"
            @click="kPage.current -= 1; loadCashierShifts()"
          >上一页</button>
          <button
            class="btn btn-ghost btn-sm"
            :disabled="cashierShifts.length < kPage.size || loading"
            @click="kPage.current += 1; loadCashierShifts()"
          >下一页</button>
        </span>
      </div>
    </div>

    <!-- 新增交接班 -->
    <ModalShell v-if="showCreate" :on-close="() => (showCreate = false)" width="720px">
      <ModalHead kicker="SHIFT HANDOVER" title="登记交接班" :sub="`门店 ${storeId()}`" :on-close="() => (showCreate = false)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">收银台ID</span><input class="field" v-model="cForm.counterId" /></label>
          <label><span class="field-label">班次日期 *</span><input class="field" type="date" v-model="cForm.shiftDate" /></label>
          <label>
            <span class="field-label">班次时段 *</span>
            <select class="field" v-model="cForm.shiftTime"><option>早班</option><option>中班</option><option>晚班</option></select>
          </label>
          <label><span class="field-label">交班人ID *</span><input class="field" v-model="cForm.fromEmpId" /></label>
          <label><span class="field-label">接班人ID *</span><input class="field" v-model="cForm.toEmpId" /></label>
          <label><span class="field-label">交接现金</span><input class="field" type="number" v-model="cForm.handoverCash" /></label>
          <label><span class="field-label">本班销售额</span><input class="field" type="number" v-model="cForm.saleAmount" /></label>
          <label><span class="field-label">本班现金收款</span><input class="field" type="number" v-model="cForm.cashAmount" /></label>
          <label><span class="field-label">长/短款差异额</span><input class="field" type="number" v-model="cForm.diffAmount" /></label>
          <label class="full"><span class="field-label">未结清小票/退货单</span><input class="field" v-model="cForm.ticketNoList" /></label>
        </div>
      </div>
      <ModalFoot note="登记后状态为待交接，需接班确认">
        <button class="btn btn-ghost" @click="showCreate = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitCreate">{{ submitting ? '提交中…' : '登记' }}</button>
      </ModalFoot>
    </ModalShell>

    <!-- 确认交接班 -->
    <ModalShell v-if="confirming" :on-close="() => (confirming = null)" width="640px">
      <ModalHead kicker="SHIFT CONFIRM" title="确认交接班" :sub="`记录 #${str(confirming.id, '')}`" :on-close="() => (confirming = null)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">接班人ID</span><input class="field" v-model="cfForm.toEmpId" /></label>
          <label><span class="field-label">监交人ID</span><input class="field" v-model="cfForm.checkerEmpId" /></label>
          <label><span class="field-label">交接现金</span><input class="field" type="number" v-model="cfForm.handoverCash" /></label>
          <label><span class="field-label">本班销售额</span><input class="field" type="number" v-model="cfForm.saleAmount" /></label>
          <label><span class="field-label">本班现金收款</span><input class="field" type="number" v-model="cfForm.cashAmount" /></label>
          <label><span class="field-label">长/短款差异额</span><input class="field" type="number" v-model="cfForm.diffAmount" /></label>
          <label class="full"><span class="field-label">未结清小票/退货单</span><input class="field" v-model="cfForm.ticketNoList" /></label>
        </div>
      </div>
      <ModalFoot note="差异为 0 记已交接，否则转差异待核">
        <button class="btn btn-ghost" @click="confirming = null">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitConfirm">{{ submitting ? '确认中…' : '确认交接' }}</button>
      </ModalFoot>
    </ModalShell>

    <!-- 交接班详情 -->
    <ModalShell v-if="detail" :on-close="() => (detail = null)" width="600px">
      <ModalHead kicker="HANDOVER DETAIL" title="交接班详情" :sub="`记录 #${str(detail.id, '')}`" :on-close="() => (detail = null)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">班次日期 / 时段</span><div>{{ str(detail.shiftDate) }} · {{ str(detail.shiftTime) }}</div></label>
          <label><span class="field-label">收银台</span><div>#{{ str(detail.counterId) }}</div></label>
          <label><span class="field-label">交班人</span><div>{{ str(detail.fromEmpId) }}</div></label>
          <label><span class="field-label">接班人</span><div>{{ str(detail.toEmpId) }}</div></label>
          <label><span class="field-label">交接现金</span><div>¥{{ money(detail.handoverCash) }}</div></label>
          <label><span class="field-label">本班销售额</span><div>¥{{ money(detail.saleAmount) }}</div></label>
          <label><span class="field-label">本班现金收款</span><div>¥{{ money(detail.cashAmount) }}</div></label>
          <label><span class="field-label">差异额</span><div>¥{{ money(detail.diffAmount) }}</div></label>
          <label><span class="field-label">监交人</span><div>{{ str(detail.checkerEmpId) }}</div></label>
          <label><span class="field-label">签字时间</span><div>{{ str(detail.signTime) }}</div></label>
          <label><span class="field-label">状态</span><div><span :class="['tag', handoverTone(num(detail.status))]">{{ HANDOVER_STATUS[num(detail.status)] ?? num(detail.status) }}</span></div></label>
          <label class="full"><span class="field-label">未结清小票/退货单</span><div>{{ str(detail.ticketNoList) }}</div></label>
        </div>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="detail = null">关闭</button></ModalFoot>
    </ModalShell>

    <!-- 排定收银班次 -->
    <ModalShell v-if="showCounterForm" :on-close="() => (showCounterForm = false)" width="640px">
      <ModalHead kicker="COUNTER SHIFT" title="排定收银班次" :sub="`门店 ${storeId()}`" :on-close="() => (showCounterForm = false)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">收银台ID</span><input class="field" v-model="csForm.counterId" /></label>
          <label><span class="field-label">班次日期 *</span><input class="field" type="date" v-model="csForm.shiftDate" /></label>
          <label>
            <span class="field-label">班次时段 *</span>
            <select class="field" v-model="csForm.shiftTime"><option>早班</option><option>中班</option><option>晚班</option></select>
          </label>
          <label><span class="field-label">负责人（员工ID）*</span><input class="field" v-model="csForm.cashierEmpId" /></label>
          <label><span class="field-label">排班人ID</span><input class="field" v-model="csForm.scheduledBy" /></label>
        </div>
        <div class="notice soft">同一收银台 + 日期 + 时段仅可存在一条班次；重复排班会提示「收银台班次已存在」。</div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="showCounterForm = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitCounter">{{ submitting ? '提交中…' : '排定' }}</button>
      </ModalFoot>
    </ModalShell>

    <!-- 收银员开班 -->
    <ModalShell v-if="showOpenForm" :on-close="() => (showOpenForm = false)" width="640px">
      <ModalHead kicker="CASHIER OPEN" title="收银员开班" :sub="`门店 ${storeId()}`" :on-close="() => (showOpenForm = false)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">收银员（员工ID）*</span><input class="field" v-model="opForm.cashierEmpId" /></label>
          <label><span class="field-label">收银台ID</span><input class="field" v-model="opForm.counterId" /></label>
          <label><span class="field-label">班次日期 *</span><input class="field" type="date" v-model="opForm.shiftDate" /></label>
          <label>
            <span class="field-label">班次时段 *</span>
            <select class="field" v-model="opForm.shiftTime"><option>早班</option><option>中班</option><option>晚班</option></select>
          </label>
          <label><span class="field-label">实际上岗时间</span><input class="field" type="datetime-local" v-model="opForm.shiftStart" /></label>
          <label><span class="field-label">开班备用金</span><input class="field" type="number" v-model="opForm.startCash" /></label>
          <label class="full"><span class="field-label">备注</span><input class="field" v-model="opForm.remark" /></label>
        </div>
      </div>
      <ModalFoot note="上岗时间留空则取当前时间">
        <button class="btn btn-ghost" @click="showOpenForm = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitOpen">{{ submitting ? '提交中…' : '开班' }}</button>
      </ModalFoot>
    </ModalShell>

    <!-- 收银员离岗 -->
    <ModalShell v-if="closing" :on-close="() => (closing = null)" width="520px">
      <ModalHead kicker="CASHIER CLOSE" title="收银员离岗" :sub="`明细 #${str(closing.id, '')}`" :on-close="() => (closing = null)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label class="full"><span class="field-label">实际离岗时间</span><input class="field" type="datetime-local" v-model="clForm.shiftEnd" /></label>
          <label class="full"><span class="field-label">备注</span><input class="field" v-model="clForm.remark" /></label>
        </div>
      </div>
      <ModalFoot note="离岗时间留空则取当前时间">
        <button class="btn btn-ghost" @click="closing = null">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitClose">{{ submitting ? '提交中…' : '确认离岗' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>