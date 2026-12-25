<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/Icon.vue'
import {
  listPurchaseOrders, createPurchaseOrder, releasePurchaseOrder, replenishSuggestions,
  listSuppliers, saveSupplier, listGoodsReceipts, receiveGoods,
  listSupplierScores, refreshSupplierScores,
} from '@/api/biz/pur'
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
const nowDateTime = () => { const d = new Date(); const p = (n: number) => String(n).padStart(2, '0'); return `${d.getFullYear()}-${p(d.getMonth()+1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}` }
const today = () => nowDateTime().slice(0, 10)

const store = useAppStore()

const showSupplierScores = async () => {
  try {
    const data = await listSupplierScores()
    const rows = listOf(data)
    store.showToast(rows.length ? `供应商评分 ${rows.length} 条，首位：${str(rows[0].supplierId)} / ${str(rows[0].score)} 分` : '暂无供应商评分')
  } catch (e) { store.showToast(`评分加载失败：${(e as Error).message}`, true) }
}
const refreshScores = async () => {
  try {
    await refreshSupplierScores()
    store.showToast('供应商评分已重算')
    await showSupplierScores()
  } catch (e) { store.showToast(`评分重算失败：${(e as Error).message}`, true) }
}
const route = useRoute()
const TAB_KEYS = ['po', 'supplier', 'receipt', 'replenish'] as const
const initialTab = TAB_KEYS.includes(String(route.query.tab) as typeof TAB_KEYS[number])
  ? String(route.query.tab) as typeof TAB_KEYS[number] : 'po'
const tab = ref<'po' | 'supplier' | 'receipt' | 'replenish'>(initialTab)
watch(() => route.query.tab, (v) => {
  if (TAB_KEYS.includes(String(v) as typeof TAB_KEYS[number])) tab.value = String(v) as typeof TAB_KEYS[number]
})
const loading = ref(false)
const PO_STATUS: Record<number, string> = { 0: '草稿', 1: '待审批', 2: '已下达', 3: '部分到货', 4: '已完成', 5: '已关闭', 6: '已作废' }

/* 采购单 */
const poStatus = ref('')
const purchaseOrders = ref<Rec[]>([])
const suppliers = ref<Rec[]>([])
const poForm = reactive<Rec>({ orderType: 1, skuId: '', purchaseQty: 1, taxPrice: 0 })
const showPoForm = ref(false)
const loadPo = async () => {
  loading.value = true
  try { purchaseOrders.value = listOf(await listPurchaseOrders({ storeId: Number(store.currentStoreId) || 1, status: poStatus.value || undefined, page: 0, size: 100 }), 'records') }
  catch (e) { purchaseOrders.value = []; store.showToast(`采购单加载失败：${(e as Error).message}`, true) }
  finally { loading.value = false }
}
const submitPo = async () => {
  const sup = suppliers.value.find((s) => str(s.id) === str(poForm.supplierId))
  if (!sup) { store.showToast('请选择供应商', true); return }
  try {
    await createPurchaseOrder({
      supplierCode: str(sup.supplierCode), storeId: Number(store.currentStoreId) || 1, orderType: Number(poForm.orderType) || 1,
      expectArriveDate: poForm.expectArriveDate || today(),
      items: [{ skuId: Number(poForm.skuId), purchaseQty: Number(poForm.purchaseQty), taxPrice: Number(poForm.taxPrice) }],
    })
    showPoForm.value = false
    store.showToast('采购单已创建')
    await loadPo()
  } catch (e) { store.showToast((e as Error).message, true) }
}
const releasePo = async (row: Rec) => {
  try { await releasePurchaseOrder(str(row.poNo)); store.showToast('采购单已下达'); await loadPo() }
  catch (e) { store.showToast((e as Error).message, true) }
}

/* 供应商 */
const supplierForm = reactive<Rec>({ supplierType: 1, creditDays: 30, coopStatus: 1, auditStatus: 1 })
const showSupplierForm = ref(false)
const loadSuppliers = async () => {
  if (!store.can('pur:supplier:view')) { suppliers.value = []; return }
  try { suppliers.value = listOf(await listSuppliers({ current: 1, size: 100 })) }
  catch (e) { suppliers.value = []; store.showToast(`供应商加载失败：${(e as Error).message}`, true) }
}
const submitSupplier = async () => {
  if (!supplierForm.supplierCode || !supplierForm.supplierName) { store.showToast('请填写供应商编码与名称', true); return }
  try {
    await saveSupplier({ supplierCode: supplierForm.supplierCode, supplierName: supplierForm.supplierName, supplierType: Number(supplierForm.supplierType) || 1, creditDays: Number(supplierForm.creditDays) || 30, contactPerson: supplierForm.contactPerson, contactPhone: supplierForm.contactPhone, mainOrigin: supplierForm.mainOrigin, coopStatus: Number(supplierForm.coopStatus) || 1, auditStatus: Number(supplierForm.auditStatus) || 1 })
    showSupplierForm.value = false
    store.showToast('供应商已保存')
    await loadSuppliers()
  } catch (e) { store.showToast((e as Error).message, true) }
}

/* 到货验收 */
const receipts = ref<Rec[]>([])
const receiptForm = reactive<Rec>({ grade: 'A', grossWeight: 0, tareWeight: 0 })
const showReceiptForm = ref(false)
const loadReceipts = async () => {
  loading.value = true
  try { receipts.value = listOf(await listGoodsReceipts({ current: 1, size: 100 }), 'records') }
  catch (e) { receipts.value = []; store.showToast(`到货单加载失败：${(e as Error).message}`, true) }
  finally { loading.value = false }
}
const submitReceipt = async () => {
  const sup = suppliers.value.find((s) => str(s.id) === str(receiptForm.supplierId))
  if (!sup) { store.showToast('请选择供应商', true); return }
  try {
    await receiveGoods({
      supplierId: Number(receiptForm.supplierId), storeId: Number(store.currentStoreId) || 1, arriveTime: nowDateTime(),
      coldChainTemp: receiptForm.coldChainTemp ? Number(receiptForm.coldChainTemp) : undefined,
      totalTareWeight: Number(receiptForm.tareWeight) || 0,
      items: [{ skuId: Number(receiptForm.skuId), grade: receiptForm.grade || 'A', grossWeight: Number(receiptForm.grossWeight) || 0, tareWeight: Number(receiptForm.tareWeight) || 0 }],
    })
    showReceiptForm.value = false
    store.showToast('到货验收已提交')
    await loadReceipts()
  } catch (e) { store.showToast((e as Error).message, true) }
}

/* 补货建议 */
const suggestions = ref<unknown>(null)
const loadSuggestions = async () => {
  loading.value = true
  try { suggestions.value = await replenishSuggestions({ storeId: Number(store.currentStoreId) || 1 }) }
  catch (e) { store.showToast(`补货建议获取失败：${(e as Error).message}`, true) }
  finally { loading.value = false }
}

onMounted(async () => { await loadSuppliers(); await loadPo(); await loadReceipts() })
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">PURCHASE · REQ-SCM</p>
        <h1 class="page-title">采购管理</h1>
        <p class="page-desc">采购单、供应商、到货验收与补货建议一站式处理；验收合格后入库并同步可售。</p>
      </div>
      <div class="page-actions"><button class="btn btn-ghost" @click="showSupplierScores">供应商评分</button><button class="btn btn-ghost" @click="refreshScores">重算评分</button><button class="btn btn-ghost" @click="loadPo(); loadSuppliers(); loadReceipts()"><Icon name="i-refresh" />刷新</button></div>
    </div>

    <div class="filter-row"><div class="filter-chips">
      <button :class="['filter-chip', tab === 'po' ? 'active' : '']" @click="tab = 'po'">采购单</button>
      <button :class="['filter-chip', tab === 'supplier' ? 'active' : '']" @click="tab = 'supplier'">供应商</button>
      <button :class="['filter-chip', tab === 'receipt' ? 'active' : '']" @click="tab = 'receipt'">到货验收</button>
      <button :class="['filter-chip', tab === 'replenish' ? 'active' : '']" @click="tab = 'replenish'; loadSuggestions()">补货建议</button>
    </div></div>

    <section v-if="tab === 'po'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">采购订单</div><button class="btn btn-primary btn-sm" @click="showPoForm = true">新建采购单</button></div>
      <div class="panel-body">
        <div class="filter-row">
          <select class="field" style="width:160px" v-model="poStatus" @change="loadPo"><option value="">全部状态</option><option v-for="(v,k) in PO_STATUS" :key="k" :value="k">{{ v }}</option></select>
        </div>
        <div v-if="showPoForm" class="panel" style="padding:12px;margin:10px 0">
          <div class="form-grid">
            <label><span class="field-label">供应商</span><select class="field" v-model="poForm.supplierId"><option value="">选择供应商</option><option v-for="s in suppliers" :key="str(s.id)" :value="s.id">{{ str(s.supplierName) }}</option></select></label>
            <label><span class="field-label">采购类型</span><select class="field" v-model="poForm.orderType"><option value="1">中心仓集采</option><option value="2">门店直采</option><option value="3">临期补采</option></select></label>
            <label><span class="field-label">要求到货</span><input class="field" type="date" v-model="poForm.expectArriveDate" /></label>
            <label><span class="field-label">SKU ID</span><input class="field" v-model="poForm.skuId" /></label>
            <label><span class="field-label">采购数量</span><input class="field" type="number" v-model.number="poForm.purchaseQty" /></label>
            <label><span class="field-label">含税单价</span><input class="field" type="number" v-model.number="poForm.taxPrice" /></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showPoForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitPo">保存</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>采购单号</th><th>供应商</th><th>金额</th><th>要求到货</th><th>状态</th><th style="text-align:right">操作</th></tr></thead>
            <tbody>
              <tr v-for="p in purchaseOrders" :key="str(p.id)"><td><b>{{ str(p.poNo) }}</b></td><td>{{ str(p.supplierName) }}</td><td>¥{{ str(p.totalAmount,'0') }}</td><td>{{ str(p.expectArriveDate) }}</td><td><span class="tag">{{ PO_STATUS[num(p.status)] ?? num(p.status) }}</span></td><td><button class="action-link" v-if="num(p.status) === 1 || num(p.status) === 0" @click="releasePo(p)">下达</button></td></tr>
              <tr v-if="loading"><td colspan="6"><div class="table-empty">加载中…</div></td></tr>
              <tr v-if="!loading && !purchaseOrders.length"><td colspan="6"><div class="table-empty">暂无采购单</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section v-if="tab === 'supplier'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">供应商</div><button class="btn btn-primary btn-sm" @click="showSupplierForm = true">新增供应商</button></div>
      <div class="panel-body">
        <div v-if="showSupplierForm" class="panel" style="padding:12px;margin-bottom:10px">
          <div class="form-grid">
            <label><span class="field-label">供应商编码</span><input class="field" v-model="supplierForm.supplierCode" /></label>
            <label><span class="field-label">供应商名称</span><input class="field" v-model="supplierForm.supplierName" /></label>
            <label><span class="field-label">联系人</span><input class="field" v-model="supplierForm.contactPerson" /></label>
            <label><span class="field-label">联系电话</span><input class="field" v-model="supplierForm.contactPhone" /></label>
            <label><span class="field-label">主营产地</span><input class="field" v-model="supplierForm.mainOrigin" /></label>
            <label><span class="field-label">账期(天)</span><input class="field" type="number" v-model.number="supplierForm.creditDays" /></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showSupplierForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitSupplier">保存</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>编码</th><th>名称</th><th>联系人</th><th>账期</th><th>合作状态</th></tr></thead>
            <tbody>
              <tr v-for="s in suppliers" :key="str(s.id)"><td>{{ str(s.supplierCode) }}</td><td>{{ str(s.supplierName) }}</td><td>{{ str(s.contactPerson,'—') }}</td><td>{{ str(s.creditDays) }} 天</td><td>{{ num(s.coopStatus) === 1 ? '合作中' : '停用' }}</td></tr>
              <tr v-if="!suppliers.length"><td colspan="5"><div class="table-empty">暂无供应商</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section v-if="tab === 'receipt'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">到货验收</div><button class="btn btn-primary btn-sm" @click="showReceiptForm = true">登记验收</button></div>
      <div class="panel-body">
        <div v-if="showReceiptForm" class="panel" style="padding:12px;margin-bottom:10px">
          <div class="form-grid">
            <label><span class="field-label">供应商</span><select class="field" v-model="receiptForm.supplierId"><option value="">选择供应商</option><option v-for="s in suppliers" :key="str(s.id)" :value="s.id">{{ str(s.supplierName) }}</option></select></label>
            <label><span class="field-label">SKU ID</span><input class="field" v-model="receiptForm.skuId" /></label>
            <label><span class="field-label">定级</span><input class="field" v-model="receiptForm.grade" /></label>
            <label><span class="field-label">毛重</span><input class="field" type="number" v-model.number="receiptForm.grossWeight" /></label>
            <label><span class="field-label">皮重</span><input class="field" type="number" v-model.number="receiptForm.tareWeight" /></label>
            <label><span class="field-label">冷链温度</span><input class="field" type="number" v-model.number="receiptForm.coldChainTemp" /></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showReceiptForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitReceipt">提交验收</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>验收单号</th><th>供应商</th><th>净重</th><th>到货时间</th><th>状态</th></tr></thead>
            <tbody>
              <tr v-for="r in receipts" :key="str(r.id)"><td><b>{{ str(r.receiptNo) }}</b></td><td>{{ str(r.supplierName) }}</td><td>{{ str(r.totalNetWeight,'0') }}</td><td>{{ str(r.arriveTime) }}</td><td><span class="tag">{{ num(r.status) === 1 ? '已入库' : '待验收' }}</span></td></tr>
              <tr v-if="loading"><td colspan="5"><div class="table-empty">加载中…</div></td></tr>
              <tr v-if="!loading && !receipts.length"><td colspan="5"><div class="table-empty">暂无到货单</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section v-if="tab === 'replenish'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">补货建议</div><button class="btn btn-ghost btn-sm" @click="loadSuggestions">刷新</button></div>
      <div class="panel-body">
        <div v-if="loading" class="table-empty">加载中…</div>
        <pre v-else style="white-space:pre-wrap;font-size:12px;color:var(--muted)">{{ JSON.stringify(suggestions, null, 2) }}</pre>
        <div class="notice soft" style="margin-top:8px">后端 /purchase-orders/replenish-suggestions 当前为 TODO 占位，可能返回空列表。</div>
      </div>
    </section>
  </section>
</template>