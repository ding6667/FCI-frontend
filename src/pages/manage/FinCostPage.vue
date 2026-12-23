<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { skuCostPage, createSkuCost } from '@/api/biz/fin'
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
const str = (v: unknown, d = '') => (v === null || v === undefined || v === '' ? d : String(v))
const money = (v: unknown) => Number(v || 0).toFixed(2)
const errText = (e: unknown) => (e as Error)?.message || '请求失败'

const store = useAppStore()
const COST_TYPE: Record<number, string> = { 1: '采购到货', 2: '移动加权', 3: '转制分摊', 4: '调拨入账' }

const loading = ref(false)
const error = ref('')
const rows = ref<Rec[]>([])
const current = ref(1)
const size = ref(10)
const total = ref(0)
const pages = ref(1)
const filterSkuId = ref('')
const filterCostType = ref('')

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const data = await skuCostPage({
      current: current.value,
      size: size.value,
      storeId: Number(store.currentStoreId) || 1,
      skuId: filterSkuId.value ? Number(filterSkuId.value) : undefined,
      costType: filterCostType.value ? Number(filterCostType.value) : undefined,
    })
    rows.value = listOf(data, 'records')
    const r = asRecord(data)
    total.value = num(r.total, rows.value.length)
    pages.value = Math.max(1, num(r.pages, Math.ceil(total.value / size.value)))
  } catch (e) {
    rows.value = []
    total.value = 0
    pages.value = 1
    error.value = errText(e)
    store.showToast(`成本列表加载失败：${errText(e)}`, true)
  } finally {
    loading.value = false
  }
}
const search = () => { current.value = 1; void load() }
const go = (p: number) => {
  if (p < 1 || p > pages.value) return
  current.value = p
  void load()
}

const form = reactive<Rec>({ skuId: '', batchId: '', costType: 1, costPrice: '', changeReason: '', refNo: '', effectiveDate: '2026-12-01' })
const formOpen = ref(false)
const saving = ref(false)
const openForm = () => {
  Object.assign(form, { skuId: '', batchId: '', costType: 1, costPrice: '', changeReason: '', refNo: '', effectiveDate: '2026-12-01' })
  formOpen.value = true
}
const submit = async () => {
  if (!form.skuId) { store.showToast('请填写 SKU ID', true); return }
  if (form.costPrice === '' || Number(form.costPrice) <= 0) { store.showToast('请填写有效的成本价', true); return }
  if (!form.effectiveDate) { store.showToast('请选择生效日', true); return }
  saving.value = true
  try {
    await createSkuCost({
      skuId: Number(form.skuId),
      storeId: Number(store.currentStoreId) || 1,
      batchId: form.batchId ? Number(form.batchId) : undefined,
      costType: Number(form.costType) || 1,
      costPrice: Number(form.costPrice),
      changeReason: str(form.changeReason) || undefined,
      refNo: str(form.refNo) || undefined,
      effectiveDate: form.effectiveDate,
    })
    formOpen.value = false
    store.showToast('成本已登记')
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">FIN · SKU COST</p>
        <h1 class="page-title">SKU 成本</h1>
        <p class="page-desc">商品批次成本与调价历史；成本口径、生效日与审批状态均以后端记录为准。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
        <button v-if="store.can('fin:cost:manage')" class="btn btn-primary" @click="openForm">登记成本</button>
      </div>
    </div>

    <div class="filter-row">
      <input class="field" style="width:150px" v-model="filterSkuId" placeholder="SKU ID" @keyup.enter="search" />
      <select class="field" style="width:160px" v-model="filterCostType">
        <option value="">全部口径</option>
        <option v-for="(label, k) in COST_TYPE" :key="k" :value="k">{{ label }}</option>
      </select>
      <button class="btn btn-ghost" @click="search">查询</button>
      <span class="sub" style="margin-left:auto">当前门店 #{{ store.currentStoreId }}</span>
    </div>

    <section class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">成本变动记录</div></div>
      <div class="panel-body">
        <div class="table-wrap">
          <table class="data-table dense" style="min-width:980px">
            <thead>
              <tr><th>ID</th><th>SKU</th><th>门店</th><th>批次</th><th>口径</th><th>本次成本</th><th>上次成本</th><th>变动原因</th><th>来源单号</th><th>生效日</th><th>审批</th></tr>
            </thead>
            <tbody>
              <tr v-if="loading"><td colspan="11"><div class="table-empty">加载中…</div></td></tr>
              <tr v-else-if="error"><td colspan="11"><div class="table-empty">{{ error }}</div></td></tr>
              <template v-else-if="rows.length">
                <tr v-for="row in rows" :key="str(row.id)">
                  <td>{{ str(row.id) }}</td>
                  <td><b>{{ str(row.skuId) }}</b></td>
                  <td>{{ str(row.storeId) }}</td>
                  <td>{{ str(row.batchId, '—') }}</td>
                  <td><span class="tag">{{ COST_TYPE[num(row.costType)] ?? num(row.costType) }}</span></td>
                  <td>¥{{ money(row.costPrice) }}</td>
                  <td>{{ row.prevCostPrice === null || row.prevCostPrice === undefined ? '—' : '¥' + money(row.prevCostPrice) }}</td>
                  <td>{{ str(row.changeReason, '—') }}</td>
                  <td>{{ str(row.refNo, '—') }}</td>
                  <td>{{ str(row.effectiveDate, '—') }}</td>
                  <td>{{ row.approvalId ? '待审批 #' + str(row.approvalId) : '—' }}</td>
                </tr>
              </template>
              <tr v-else><td colspan="11"><div class="table-empty">暂无成本记录</div></td></tr>
            </tbody>
          </table>
        </div>
        <div class="table-foot">
          <span>共 {{ total }} 条 · 第 {{ current }} / {{ pages }} 页</span>
          <span>
            <button class="btn btn-ghost btn-sm" :disabled="current <= 1" @click="go(current - 1)">上一页</button>
            <button class="btn btn-ghost btn-sm" style="margin-left:8px" :disabled="current >= pages" @click="go(current + 1)">下一页</button>
          </span>
        </div>
      </div>
    </section>

    <ModalShell v-if="formOpen" :on-close="() => (formOpen = false)" width="min(560px,100%)">
      <ModalHead kicker="SKU COST · REGISTER" title="登记 / 调整成本" sub="成本登记写入变动历史；涨幅超阈值时后端返回待审批单。" :on-close="() => (formOpen = false)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">SKU ID *</span><input class="field" v-model="form.skuId" placeholder="1" /></label>
          <label><span class="field-label">批次 ID</span><input class="field" v-model="form.batchId" placeholder="可选" /></label>
          <label><span class="field-label">成本口径</span>
            <select class="field" v-model.number="form.costType">
              <option :value="1">采购到货</option>
              <option :value="2">移动加权</option>
              <option :value="3">转制分摊</option>
              <option :value="4">调拨入账</option>
            </select>
          </label>
          <label><span class="field-label">成本价 *</span><input class="field" type="number" step="0.01" v-model.number="form.costPrice" placeholder="6.80" /></label>
          <label><span class="field-label">变动原因</span><input class="field" v-model="form.changeReason" placeholder="产地涨价" /></label>
          <label><span class="field-label">来源单号</span><input class="field" v-model="form.refNo" placeholder="GR20261201001" /></label>
          <label><span class="field-label">生效日 *</span><input class="field" type="date" v-model="form.effectiveDate" /></label>
        </div>
      </div>
      <ModalFoot note="门店取自当前登录门店">
        <button class="btn btn-ghost" :disabled="saving" @click="formOpen = false">取消</button>
        <button class="btn btn-primary" :disabled="saving" @click="submit">{{ saving ? '保存中…' : '保存' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>