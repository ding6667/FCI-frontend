<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { biDashboard, activeMetrics, queryMetric, drillMetric, reconPage, autoMatchRecon } from '@/api/biz/fin'
import { useAppStore } from '@/store/useAppStore'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
const listOf = (v: unknown, ...keys: string[]): Rec[] => {
  if (Array.isArray(v)) return v as Rec[]
  const r = asRecord(v)
  for (const k of keys) if (Array.isArray(r[k])) return r[k] as Rec[]
  if (Array.isArray(r.records)) return r.records as Rec[]
  return []
}
const num = (v: unknown, d = 0) => { const n = Number(v); return Number.isFinite(n) ? n : d }
const str = (v: unknown, d = '') => (v === null || v === undefined ? d : String(v))
const money = (v: unknown) => Number(v || 0).toFixed(2)
const today = () => { const d = new Date(); const p = (n: number) => String(n).padStart(2, '0'); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}` }

const store = useAppStore()
const statDate = ref(today())
const loading = ref(false)

const dashboard = ref<Rec>({})
const metrics = ref<Rec[]>([])
const selectedMetric = ref('')
const dimension = ref('store')
const metricValue = ref<unknown>(null)
const drillRows = ref<Rec[]>([])
const recon = ref<Rec[]>([])
const MATCH_STATUS: Record<number, string> = { 0: '待匹配', 1: '已匹配', 2: '平台单边', 3: '系统单边', 4: '金额不符', 5: '挂账' }

const storeId = () => Number(store.currentStoreId) || 1

const loadDashboard = async () => {
  loading.value = true
  try { dashboard.value = asRecord(await biDashboard({ statDate: statDate.value, storeId: storeId() })) }
  catch (e) { dashboard.value = {}; store.showToast(`看板加载失败：${(e as Error).message}`, true) }
  finally { loading.value = false }
}
const loadMetrics = async () => {
  try {
    metrics.value = listOf(await activeMetrics())
    if (!selectedMetric.value && metrics.value.length) selectedMetric.value = str(metrics.value[0].metricCode)
  } catch (e) { metrics.value = []; store.showToast(`指标加载失败：${(e as Error).message}`, true) }
}
const loadMetric = async () => {
  if (!selectedMetric.value) return
  try { metricValue.value = await queryMetric(selectedMetric.value, { dateFrom: statDate.value, dateTo: statDate.value, storeId: storeId() }) }
  catch (e) { metricValue.value = null; store.showToast((e as Error).message, true) }
}
const loadDrill = async () => {
  if (!selectedMetric.value) return
  try { drillRows.value = listOf(await drillMetric(selectedMetric.value, { dimension: dimension.value, dateFrom: statDate.value, dateTo: statDate.value, storeId: storeId() })) }
  catch (e) { drillRows.value = []; store.showToast((e as Error).message, true) }
}
const loadRecon = async () => {
  try { recon.value = listOf(await reconPage({ current: 1, size: 100 }), 'records') }
  catch (e) { recon.value = []; store.showToast(`对账加载失败：${(e as Error).message}`, true) }
}
const runAutoMatch = async () => {
  try { await autoMatchRecon({}); store.showToast('已执行自动对账'); await loadRecon() }
  catch (e) { store.showToast((e as Error).message, true) }
}

onMounted(async () => { await loadDashboard(); await loadMetrics(); await loadRecon() })
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">BI & RECONCILIATION · FIN</p>
        <h1 class="page-title">经营看板。</h1>
        <p class="page-desc">经营指标、指标下钻与支付对账；金额与状态均以后端为准。</p>
      </div>
      <div class="page-actions">
        <input class="field" type="date" style="width:160px" v-model="statDate" @change="loadDashboard()" />
        <button class="btn btn-ghost" @click="loadDashboard(); loadMetrics(); loadRecon()"><Icon name="i-refresh" />刷新</button>
      </div>
    </div>

    <div class="stock-stat-grid">
      <div class="stock-stat"><div class="ss-icon"><Icon name="i-receipt" /></div><div><b>¥{{ money(dashboard.saleAmount) }}</b><span>销售额</span></div></div>
      <div class="stock-stat green"><div class="ss-icon"><Icon name="i-tag" /></div><div><b>¥{{ money(dashboard.grossProfit) }}</b><span>毛利 · {{ str(dashboard.grossMargin, '0') }}%</span></div></div>
      <div class="stock-stat"><div class="ss-icon"><Icon name="i-orders" /></div><div><b>{{ str(dashboard.orderCount, '0') }}</b><span>订单笔数</span></div></div>
      <div class="stock-stat warn"><div class="ss-icon"><Icon name="i-warn" /></div><div><b>¥{{ money(dashboard.wasteAmount) }}</b><span>损耗额 · 临期 {{ str(dashboard.nearExpiryBatchCount, '0') }} 批</span></div></div>
    </div>

    <section class="panel ops-panel" style="margin-top:14px">
      <div class="panel-head"><div class="panel-title">指标查询与下钻</div></div>
      <div class="panel-body">
        <div class="filter-row">
          <select class="field" style="width:240px" v-model="selectedMetric">
            <option value="">选择指标</option>
            <option v-for="m in metrics" :key="str(m.metricCode)" :value="str(m.metricCode)">{{ str(m.metricCode) }} · {{ str(m.metricName) }}</option>
          </select>
          <select class="field" style="width:150px" v-model="dimension">
            <option value="store">门店</option><option value="category">品类</option><option value="channel">渠道</option><option value="time">时段</option><option value="sku">SKU</option><option value="supplier">供应商</option>
          </select>
          <button class="btn btn-ghost" @click="loadMetric">查询指标</button>
          <button class="btn btn-primary" @click="loadDrill">下钻</button>
        </div>
        <pre v-if="metricValue" style="white-space:pre-wrap;font-size:12px;color:var(--muted)">{{ JSON.stringify(metricValue, null, 2) }}</pre>
        <div class="table-wrap" style="margin-top:10px">
          <table class="data-table">
            <thead><tr><th>维度</th><th>指标值</th></tr></thead>
            <tbody>
              <tr v-for="(row, i) in drillRows" :key="i"><td>{{ str(row[dimension] ?? row.dimension ?? row.dimValue ?? '—') }}</td><td>{{ str(row.value ?? row.metricValue ?? JSON.stringify(row)) }}</td></tr>
              <tr v-if="!drillRows.length"><td colspan="2"><div class="table-empty">暂无下钻数据</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section class="panel ops-panel" style="margin-top:14px">
      <div class="panel-head"><div class="panel-title">支付对账</div><button class="btn btn-primary btn-sm" @click="runAutoMatch">自动对账</button></div>
      <div class="panel-body">
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>对账单号</th><th>渠道</th><th>订单号</th><th>平台金额</th><th>系统金额</th><th>差异</th><th>状态</th></tr></thead>
            <tbody>
              <tr v-for="r in recon" :key="str(r.id)"><td><b>{{ str(r.reconNo) }}</b></td><td>{{ str(r.channel) }}</td><td>{{ str(r.orderNo,'—') }}</td><td>¥{{ money(r.platformAmount) }}</td><td>¥{{ money(r.systemAmount) }}</td><td>¥{{ money(r.diffAmount) }}</td><td><span class="tag">{{ MATCH_STATUS[num(r.matchStatus)] ?? num(r.matchStatus) }}</span></td></tr>
              <tr v-if="!recon.length"><td colspan="7"><div class="table-empty">暂无对账明细</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  </section>
</template>