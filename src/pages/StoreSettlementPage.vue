<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalHead, ModalFoot } from '@/components/ModalShell.vue'
import {
  listDailySettlements, submitDailySettlement, reviewDailySettlement,
  dailySettle, handleSettleDiff,
  recordWeighing, listWeighingRecords,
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

const SETTLE_STATUS: Record<number, string> = { 0: '待结', 1: '已平账', 2: '复核已平', 3: '挂账待核' }
const statusTone = (s: number) => (s === 1 || s === 2 ? 'tag-green' : s === 3 ? 'tag-red' : 'tag-amber')
const DIFF_LEVEL: Record<number, string> = { 1: '平账', 2: '复核平账', 3: '挂账上报' }
const WEIGH_SOURCE: Record<number, string> = { 1: '店内电子秤', 2: '拣货复秤', 3: '争议复秤', 4: '手工改重' }

const tab = ref<'settle' | 'weigh'>('settle')
const loading = ref(false)
const submitting = ref(false)

/* ───────── 日结 ───────── */
const settles = ref<Rec[]>([])
const settleTotal = ref(0)
const sFilter = reactive({ bizDate: DEFAULT_DATE, status: '', counterId: '' })
const sPage = reactive({ current: 1, size: 20 })

const loadSettles = async () => {
  loading.value = true
  try {
    const data = await listDailySettlements({
      storeId: storeId(),
      counterId: numOrUndef(sFilter.counterId),
      bizDate: sFilter.bizDate || undefined,
      status: sFilter.status === '' ? undefined : Number(sFilter.status),
      current: sPage.current,
      size: sPage.size,
    })
    settles.value = listOf(data)
    settleTotal.value = num(asRecord(data).total, settles.value.length)
  } catch (e) {
    settles.value = []
    settleTotal.value = 0
    store.showToast(`日结单加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}
const settleStats = computed(() => ({
  total: settleTotal.value,
  pending: settles.value.filter((r) => num(r.status) === 0).length,
  balanced: settles.value.filter((r) => num(r.status) === 1 || num(r.status) === 2).length,
  hold: settles.value.filter((r) => num(r.status) === 3).length,
}))

/* 一键生成日结（POST /settlements:daily?storeId&bizDate） */
const quickSettle = async () => {
  submitting.value = true
  try {
    const vo = asRecord(await dailySettle({ storeId: storeId(), bizDate: sFilter.bizDate || DEFAULT_DATE }))
    const lvl = num(vo.diffLevel)
    store.showToast(`日结已生成：差异 ¥${money(vo.diffAmount)} · ${DIFF_LEVEL[lvl] ?? lvl}`)
    await loadSettles()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* 提交日结单（POST /daily-settlements） */
const showSubmit = ref(false)
const subForm = reactive<Rec>({})
const openSubmit = () => {
  Object.assign(subForm, {
    counterId: '0', bizDate: sFilter.bizDate || DEFAULT_DATE, orderCount: 0,
    receivableAmount: 0, receivedAmount: 0, cashAmount: 0, wechatAmount: 0,
    alipayAmount: 0, platformAmount: 0, refundAmount: 0, diffReason: '', cashierEmpId: empId() ?? '',
  })
  showSubmit.value = true
}
const submitForm = async () => {
  if (!str(subForm.bizDate, '')) {
    store.showToast('营业日期为必填', true)
    return
  }
  submitting.value = true
  try {
    await submitDailySettlement({
      storeId: storeId(),
      counterId: Number(subForm.counterId) || 0,
      bizDate: subForm.bizDate,
      orderCount: Number(subForm.orderCount) || 0,
      receivableAmount: Number(subForm.receivableAmount) || 0,
      receivedAmount: Number(subForm.receivedAmount) || 0,
      cashAmount: Number(subForm.cashAmount) || 0,
      wechatAmount: Number(subForm.wechatAmount) || 0,
      alipayAmount: Number(subForm.alipayAmount) || 0,
      platformAmount: Number(subForm.platformAmount) || 0,
      refundAmount: Number(subForm.refundAmount) || 0,
      diffReason: subForm.diffReason || undefined,
      cashierEmpId: numOrUndef(subForm.cashierEmpId),
    })
    showSubmit.value = false
    store.showToast('日结单已提交')
    await loadSettles()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* 复核日结（PUT /daily-settlements/{id}/review，仅 status 0/3） */
const reviewing = ref<Rec | null>(null)
const rvForm = reactive<Rec>({})
const openReview = (row: Rec) => {
  Object.assign(rvForm, {
    checkerEmpId: empId() ?? '', diffReason: str(row.diffReason, ''), signUrl: str(row.signUrl, ''), approvalId: '',
  })
  reviewing.value = row
}
const submitReview = async () => {
  if (!reviewing.value) return
  submitting.value = true
  try {
    await reviewDailySettlement(str(reviewing.value.id, ''), {
      checkerEmpId: numOrUndef(rvForm.checkerEmpId),
      diffReason: rvForm.diffReason || undefined,
      signUrl: rvForm.signUrl || undefined,
      approvalId: numOrUndef(rvForm.approvalId),
    })
    reviewing.value = null
    store.showToast('日结单已复核')
    await loadSettles()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* 差异处置（POST /settlements/{id}:handle-diff） */
const diffing = ref<Rec | null>(null)
const dfForm = reactive<Rec>({ reason: '', approverEmpId: '' })
const openDiff = (row: Rec) => {
  Object.assign(dfForm, { reason: str(row.diffReason, ''), approverEmpId: empId() ?? '' })
  diffing.value = row
}
const submitDiff = async () => {
  if (!diffing.value) return
  if (!str(dfForm.reason, '').trim()) {
    store.showToast('差异原因为必填', true)
    return
  }
  submitting.value = true
  try {
    await handleSettleDiff(str(diffing.value.id, ''), {
      reason: dfForm.reason.trim(),
      approverEmpId: numOrUndef(dfForm.approverEmpId),
    })
    diffing.value = null
    store.showToast('差异已处置')
    await loadSettles()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* ───────── 称重 ───────── */
const weighings = ref<Rec[]>([])
const weighTotal = ref(0)
const wFilter = reactive({ weighSource: '', skuId: '', orderId: '' })
const wPage = reactive({ current: 1, size: 20 })
const loadWeighings = async () => {
  loading.value = true
  try {
    const data = await listWeighingRecords({
      storeId: storeId(),
      weighSource: wFilter.weighSource === '' ? undefined : Number(wFilter.weighSource),
      skuId: numOrUndef(wFilter.skuId),
      orderId: numOrUndef(wFilter.orderId),
      current: wPage.current,
      size: wPage.size,
    })
    weighings.value = listOf(data)
    weighTotal.value = num(asRecord(data).total, weighings.value.length)
  } catch (e) {
    weighings.value = []
    weighTotal.value = 0
    store.showToast(`称重记录加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}

/* 称重计价（POST /weighings） */
const showWeigh = ref(false)
const wForm = reactive<Rec>({})
const openWeigh = () => {
  Object.assign(wForm, {
    grossWeight: 0, tareWeight: 0, unitPrice: 0, skuId: '', batchId: '', counterId: '1',
    orderId: '', scaleNo: 'SCALE-01',
  })
  showWeigh.value = true
}
const submitWeigh = async () => {
  if (Number(wForm.grossWeight) <= 0) {
    store.showToast('毛重必须大于 0', true)
    return
  }
  submitting.value = true
  try {
    const vo = asRecord(await recordWeighing({
      storeId: storeId(),
      counterId: numOrUndef(wForm.counterId),
      orderId: numOrUndef(wForm.orderId),
      skuId: numOrUndef(wForm.skuId),
      batchId: numOrUndef(wForm.batchId),
      grossWeight: Number(wForm.grossWeight) || 0,
      tareWeight: Number(wForm.tareWeight) || 0,
      unitPrice: Number(wForm.unitPrice) || 0,
      scaleNo: wForm.scaleNo || undefined,
      operatorEmpId: empId(),
    }))
    showWeigh.value = false
    store.showToast(`称重完成：净重 ${str(vo.netWeight)}kg · 计价 ¥${money(vo.calcAmount)}`)
    wFilter.skuId = ''
    wPage.current = 1
    await loadWeighings()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

const switchTab = (next: 'settle' | 'weigh') => {
  tab.value = next
  if (next === 'settle') void loadSettles()
  else void loadWeighings()
}

onMounted(() => {
  void loadSettles()
})
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">STORE · 日结与称重</p>
        <h1 class="page-title">日结与称重</h1>
        <p class="page-desc">日结长短款分级核对、差异处置与复核；散称称重计价留证，只追加不覆盖。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="switchTab(tab)"><Icon name="i-refresh" />刷新</button>
        <button v-if="tab === 'settle'" class="btn btn-ghost" :disabled="submitting" @click="quickSettle">
          <Icon name="i-check" />一键生成日结
        </button>
        <button v-if="tab === 'settle'" class="btn btn-primary" @click="openSubmit"><Icon name="i-plus" />提交日结单</button>
        <button v-if="tab === 'weigh'" class="btn btn-primary" @click="openWeigh"><Icon name="i-scale" />称重计价</button>
      </div>
    </div>

    <div class="stock-stat-grid">
      <div class="stock-stat">
        <div class="ss-icon"><Icon name="i-receipt" /></div>
        <div><b>{{ settleStats.total }}</b><span>日结单</span></div>
      </div>
      <div class="stock-stat amber">
        <div class="ss-icon"><Icon name="i-clock" /></div>
        <div><b>{{ settleStats.pending }}</b><span>待结</span></div>
      </div>
      <div class="stock-stat">
        <div class="ss-icon"><Icon name="i-check" /></div>
        <div><b>{{ settleStats.balanced }}</b><span>已平账</span></div>
      </div>
      <div class="stock-stat red">
        <div class="ss-icon"><Icon name="i-warn" /></div>
        <div><b>{{ settleStats.hold }}</b><span>挂账待核</span></div>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button :class="['filter-chip', tab === 'settle' ? 'active' : '']" @click="switchTab('settle')">日结核对</button>
        <button :class="['filter-chip', tab === 'weigh' ? 'active' : '']" @click="switchTab('weigh')">称重记录</button>
      </div>
    </div>

    <!-- 日结 -->
    <div v-if="tab === 'settle'" class="table-wrap">
      <div class="filter-row" style="padding: 10px 12px 0">
        <div class="filter-tools">
          <input class="field" type="date" style="width: 150px" v-model="sFilter.bizDate" />
          <input class="field" style="width: 110px" placeholder="收银台ID" v-model="sFilter.counterId" />
          <select class="field" style="width: 130px" v-model="sFilter.status">
            <option value="">全部状态</option>
            <option value="0">待结</option>
            <option value="1">已平账</option>
            <option value="2">复核已平</option>
            <option value="3">挂账待核</option>
          </select>
          <button class="btn btn-ghost btn-sm" @click="sPage.current = 1; loadSettles()">筛选</button>
        </div>
      </div>
      <table class="data-table">
        <thead>
          <tr>
            <th>营业日期</th>
            <th>收银台</th>
            <th>订单数</th>
            <th>应收</th>
            <th>实收</th>
            <th>差异</th>
            <th>分级</th>
            <th>状态</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="settles.length">
            <tr v-for="row in settles" :key="str(row.id, '')">
              <td>{{ str(row.bizDate) }}</td>
              <td>{{ num(row.counterId) === 0 ? '全店汇总' : `#${str(row.counterId)}` }}</td>
              <td class="num">{{ num(row.orderCount) }}</td>
              <td class="num">¥{{ money(row.receivableAmount) }}</td>
              <td class="num">¥{{ money(row.receivedAmount) }}</td>
              <td>
                <span :class="num(row.diffAmount) === 0 ? 'num' : 'num qty-low'">¥{{ money(row.diffAmount) }}</span>
              </td>
              <td>{{ DIFF_LEVEL[num(row.diffLevel)] ?? num(row.diffLevel) }}</td>
              <td><span :class="['tag', statusTone(num(row.status))]">{{ SETTLE_STATUS[num(row.status)] ?? num(row.status) }}</span></td>
              <td>
                <div class="row-actions">
                  <button v-if="num(row.status) === 0 || num(row.status) === 3" class="action-link" @click="openReview(row)">复核</button>
                  <button v-if="num(row.diffLevel) >= 2 && num(row.status) !== 2" class="action-link" @click="openDiff(row)">差异处置</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="9"><div class="table-empty">{{ loading ? '加载中…' : '暂无日结单' }}</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ settleTotal }}</b> 条 · 第 {{ sPage.current }} 页 · 差异分级：≤0.5 平账 / ≤5 复核平账 / &gt;5 挂账上报</span>
        <span style="display: inline-flex; gap: 8px">
          <button
            class="btn btn-ghost btn-sm"
            :disabled="sPage.current <= 1 || loading"
            @click="sPage.current -= 1; loadSettles()"
          >上一页</button>
          <button
            class="btn btn-ghost btn-sm"
            :disabled="settles.length < sPage.size || loading"
            @click="sPage.current += 1; loadSettles()"
          >下一页</button>
        </span>
      </div>
    </div>

    <!-- 称重 -->
    <div v-if="tab === 'weigh'" class="table-wrap">
      <div class="filter-row" style="padding: 10px 12px 0">
        <div class="filter-tools">
          <select class="field" style="width: 150px" v-model="wFilter.weighSource">
            <option value="">全部来源</option>
            <option value="1">店内电子秤</option>
            <option value="2">拣货复秤</option>
            <option value="3">争议复秤</option>
            <option value="4">手工改重</option>
          </select>
          <input class="field" style="width: 110px" placeholder="SKU ID" v-model="wFilter.skuId" />
          <input class="field" style="width: 110px" placeholder="订单ID" v-model="wFilter.orderId" />
          <button class="btn btn-ghost btn-sm" @click="wPage.current = 1; loadWeighings()">筛选</button>
        </div>
      </div>
      <table class="data-table">
        <thead>
          <tr>
            <th>称重流水号</th>
            <th>收银台</th>
            <th>SKU</th>
            <th>来源</th>
            <th>毛重</th>
            <th>皮重</th>
            <th>净重</th>
            <th>单价</th>
            <th>计价金额</th>
            <th>补差</th>
            <th>称重时间</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="weighings.length">
            <tr v-for="row in weighings" :key="str(row.id, '')">
              <td><b>{{ str(row.weighNo) }}</b></td>
              <td>#{{ str(row.counterId) }}</td>
              <td>{{ str(row.skuId) }}</td>
              <td>{{ WEIGH_SOURCE[num(row.weighSource)] ?? num(row.weighSource) }}</td>
              <td class="num">{{ str(row.grossWeight) }}kg</td>
              <td class="num">{{ str(row.tareWeight) }}kg</td>
              <td class="num">{{ str(row.netWeight) }}kg</td>
              <td class="num">¥{{ money(row.unitPrice) }}</td>
              <td class="num">¥{{ money(row.calcAmount) }}</td>
              <td>
                <span :class="num(row.diffFlag) === 1 ? 'num qty-low' : 'num'">¥{{ money(row.diffAmount) }}</span>
              </td>
              <td>{{ str(row.createTime) }}</td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="11"><div class="table-empty">{{ loading ? '加载中…' : '暂无称重记录' }}</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ weighTotal }}</b> 条 · 第 {{ wPage.current }} 页 · 计价：净重(kg) × 2 × 单价(元/500g)</span>
        <span style="display: inline-flex; gap: 8px">
          <button
            class="btn btn-ghost btn-sm"
            :disabled="wPage.current <= 1 || loading"
            @click="wPage.current -= 1; loadWeighings()"
          >上一页</button>
          <button
            class="btn btn-ghost btn-sm"
            :disabled="weighings.length < wPage.size || loading"
            @click="wPage.current += 1; loadWeighings()"
          >下一页</button>
        </span>
      </div>
    </div>

    <!-- 提交日结单 -->
    <ModalShell v-if="showSubmit" :on-close="() => (showSubmit = false)" width="760px">
      <ModalHead kicker="DAILY SETTLEMENT" title="提交日结单" :sub="`门店 ${storeId()}`" :on-close="() => (showSubmit = false)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">收银台ID（0=全店汇总）</span><input class="field" v-model="subForm.counterId" /></label>
          <label><span class="field-label">营业日期 *</span><input class="field" type="date" v-model="subForm.bizDate" /></label>
          <label><span class="field-label">订单笔数</span><input class="field" type="number" v-model="subForm.orderCount" /></label>
          <label><span class="field-label">当班收银员ID</span><input class="field" v-model="subForm.cashierEmpId" /></label>
          <label><span class="field-label">应收合计</span><input class="field" type="number" v-model="subForm.receivableAmount" /></label>
          <label><span class="field-label">实收合计</span><input class="field" type="number" v-model="subForm.receivedAmount" /></label>
          <label><span class="field-label">现金</span><input class="field" type="number" v-model="subForm.cashAmount" /></label>
          <label><span class="field-label">微信</span><input class="field" type="number" v-model="subForm.wechatAmount" /></label>
          <label><span class="field-label">支付宝</span><input class="field" type="number" v-model="subForm.alipayAmount" /></label>
          <label><span class="field-label">三方平台代收</span><input class="field" type="number" v-model="subForm.platformAmount" /></label>
          <label><span class="field-label">当日退款</span><input class="field" type="number" v-model="subForm.refundAmount" /></label>
          <label class="full"><span class="field-label">差异原因</span><input class="field" v-model="subForm.diffReason" /></label>
        </div>
        <div class="notice soft">差异＝实收−应收，由后端分级：≤0.5 平账 / ≤5 复核平账 / &gt;5 挂账上报。</div>
      </div>
      <ModalFoot note="同店+收银台+营业日+收银员幂等覆盖">
        <button class="btn btn-ghost" @click="showSubmit = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitForm">{{ submitting ? '提交中…' : '提交' }}</button>
      </ModalFoot>
    </ModalShell>

    <!-- 复核日结 -->
    <ModalShell v-if="reviewing" :on-close="() => (reviewing = null)" width="560px">
      <ModalHead kicker="SETTLEMENT REVIEW" title="复核日结单" :sub="`单 #${str(reviewing.id, '')}`" :on-close="() => (reviewing = null)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">复核人ID</span><input class="field" v-model="rvForm.checkerEmpId" /></label>
          <label><span class="field-label">挂账上报审批ID</span><input class="field" v-model="rvForm.approvalId" /></label>
          <label class="full"><span class="field-label">差异原因</span><input class="field" v-model="rvForm.diffReason" /></label>
          <label class="full"><span class="field-label">签字版日结单地址</span><input class="field" v-model="rvForm.signUrl" /></label>
        </div>
        <div class="notice soft">仅「待结 / 挂账待核」状态可复核，复核后置为复核已平。</div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="reviewing = null">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitReview">{{ submitting ? '提交中…' : '确认复核' }}</button>
      </ModalFoot>
    </ModalShell>

    <!-- 差异处置 -->
    <ModalShell v-if="diffing" :on-close="() => (diffing = null)" width="520px">
      <ModalHead kicker="DIFF HANDLE" title="长短款差异处置" :sub="`单 #${str(diffing.id, '')}`" :on-close="() => (diffing = null)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label class="full"><span class="field-label">差异原因 *</span><input class="field" v-model="dfForm.reason" /></label>
          <label class="full"><span class="field-label">复核人ID</span><input class="field" v-model="dfForm.approverEmpId" /></label>
        </div>
        <div class="notice soft">挂账上报（分级3）处置后置挂账待核，其余置复核已平。</div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="diffing = null">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitDiff">{{ submitting ? '提交中…' : '确认处置' }}</button>
      </ModalFoot>
    </ModalShell>

    <!-- 称重计价 -->
    <ModalShell v-if="showWeigh" :on-close="() => (showWeigh = false)" width="640px">
      <ModalHead kicker="WEIGH" title="称重计价" :sub="`门店 ${storeId()}`" :on-close="() => (showWeigh = false)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">SKU ID</span><input class="field" v-model="wForm.skuId" /></label>
          <label><span class="field-label">批次ID</span><input class="field" v-model="wForm.batchId" /></label>
          <label><span class="field-label">收银台ID</span><input class="field" v-model="wForm.counterId" /></label>
          <label><span class="field-label">关联订单ID</span><input class="field" v-model="wForm.orderId" /></label>
          <label><span class="field-label">毛重(kg) *</span><input class="field" type="number" v-model="wForm.grossWeight" /></label>
          <label><span class="field-label">皮重(kg)</span><input class="field" type="number" v-model="wForm.tareWeight" /></label>
          <label><span class="field-label">单价(元/500g)</span><input class="field" type="number" v-model="wForm.unitPrice" /></label>
          <label><span class="field-label">电子秤设备号</span><input class="field" v-model="wForm.scaleNo" /></label>
        </div>
        <div class="notice soft">皮重不得大于毛重；金额＝净重 × 2 × 单价，由后端计算。</div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="showWeigh = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitWeigh">{{ submitting ? '提交中…' : '确认称重' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>