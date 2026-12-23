<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import {
  listChannelAllocs, createChannelAlloc, updateChannelAlloc, deleteChannelAlloc, syncChannelAlloc,
} from '@/api/biz/omp'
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
const toDT = (v: unknown) => { const s = str(v); return s ? s.replace('T', ' ').slice(0, 19) : '—' }

const store = useAppStore()
const loading = ref(false)
const rows = ref<Rec[]>([])
const page = reactive({ current: 1, size: 10, total: 0, pages: 0 })
const filters = reactive<{ storeId: string; skuId: string; channel: string; syncStatus: string }>({
  storeId: String(store.currentStoreId || '1'), skuId: '', channel: '', syncStatus: '',
})
const CHANNELS = ['POS', 'SELF_MP', 'MEITUAN', 'ELEME', 'DOUYIN']
const SYNC_STATUS: Record<number, string> = { 0: '待同步', 1: '已同步', 2: '同步失败' }
const syncTone = (v: number) => (v === 1 ? 'tag-green' : v === 2 ? 'tag-red' : 'tag-soft')

const load = async () => {
  loading.value = true
  try {
    const res = await listChannelAllocs({
      current: page.current,
      size: page.size,
      storeId: filters.storeId.trim() === '' ? undefined : Number(filters.storeId),
      skuId: filters.skuId.trim() === '' ? undefined : Number(filters.skuId),
      channel: filters.channel || undefined,
      syncStatus: filters.syncStatus === '' ? undefined : Number(filters.syncStatus),
    })
    rows.value = listOf(res, 'records')
    const r = asRecord(res)
    page.total = num(r.total)
    page.pages = num(r.pages)
    page.current = num(r.pageNum, page.current)
  } catch (e) {
    rows.value = []
    page.total = 0
    page.pages = 0
    store.showToast(`渠道分配加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}
const search = () => { page.current = 1; load() }
const goto = (p: number) => {
  if (p < 1) return
  if (page.pages > 0 && p > page.pages) return
  page.current = p
  load()
}

const stats = computed(() => ({
  synced: rows.value.filter((r) => num(r.syncStatus) === 1).length,
  failed: rows.value.filter((r) => num(r.syncStatus) === 2).length,
  pending: rows.value.filter((r) => num(r.syncStatus) === 0).length,
}))

/* 新增 / 编辑 */
const showForm = ref(false)
const submitting = ref(false)
const editingId = ref<number | string | null>(null)
const blankForm = () => ({
  skuId: 1, storeId: Number(store.currentStoreId) || 1, channel: 'SELF_MP', allocRatio: 0.5,
  totalAvailable: 0, allocQty: 0, lockedQty: 0, conservativeFlag: 0, syncStatus: 0, failReason: '',
})
const form = reactive<Rec>(blankForm())
const openCreate = () => { editingId.value = null; Object.assign(form, blankForm()); showForm.value = true }
const openEdit = (row: Rec) => {
  editingId.value = str(row.id)
  Object.assign(form, {
    skuId: num(row.skuId),
    storeId: num(row.storeId),
    channel: str(row.channel, 'SELF_MP'),
    allocRatio: num(row.allocRatio),
    totalAvailable: num(row.totalAvailable),
    allocQty: num(row.allocQty),
    lockedQty: num(row.lockedQty),
    conservativeFlag: num(row.conservativeFlag),
    syncStatus: num(row.syncStatus),
    failReason: str(row.failReason),
  })
  showForm.value = true
}
const submit = async () => {
  const skuId = Number(form.skuId)
  const storeId = Number(form.storeId)
  const ratio = Number(form.allocRatio)
  if (!skuId || !storeId || !str(form.channel)) { store.showToast('请填写 SKU、门店与渠道', true); return }
  if (!Number.isFinite(ratio) || ratio < 0 || ratio > 1) { store.showToast('分配比例须在 0~1 之间', true); return }
  submitting.value = true
  const body: Rec = {
    skuId,
    storeId,
    channel: str(form.channel),
    allocRatio: ratio,
    totalAvailable: Number(form.totalAvailable) || 0,
    allocQty: Number(form.allocQty) || 0,
    lockedQty: Number(form.lockedQty) || 0,
    conservativeFlag: num(form.conservativeFlag),
    syncStatus: num(form.syncStatus),
    failReason: str(form.failReason).trim() || undefined,
  }
  try {
    if (editingId.value != null) {
      await updateChannelAlloc(editingId.value, body)
      store.showToast('渠道分配已更新')
    } else {
      await createChannelAlloc(body)
      store.showToast('渠道分配已创建')
    }
    showForm.value = false
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* 同步 */
const showSync = ref(false)
const syncing = ref(false)
const syncTarget = ref<Rec | null>(null)
const syncForm = reactive<{ syncStatus: number; failReason: string }>({ syncStatus: 1, failReason: '' })
const openSync = (row: Rec) => {
  syncTarget.value = row
  syncForm.syncStatus = 1
  syncForm.failReason = ''
  showSync.value = true
}
const submitSync = async () => {
  if (!syncTarget.value) return
  syncing.value = true
  try {
    await syncChannelAlloc(str(syncTarget.value.id), {
      syncStatus: syncForm.syncStatus,
      failReason: syncForm.syncStatus === 2 ? (syncForm.failReason.trim() || '平台接口同步失败') : '',
    })
    store.showToast(syncForm.syncStatus === 2 ? '已记录同步失败，按保守值下发' : '已记录同步成功')
    showSync.value = false
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    syncing.value = false
  }
}

/* 删除 */
const removeRow = async (row: Rec) => {
  if (!window.confirm(`确认删除 SKU ${str(row.skuId)} / 门店 ${str(row.storeId)} / ${str(row.channel)} 的分配？`)) return
  try {
    await deleteChannelAlloc(str(row.id))
    store.showToast('渠道分配已删除')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  }
}

onMounted(load)
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">OMP · CHANNEL ALLOC</p>
        <h1 class="page-title">渠道分配</h1>
        <p class="page-desc">按 SKU+门店+渠道 分配线上可售量与比例，记录同步结果；同步失败时按保守值下发。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreate"><Icon name="i-plus" />新增分配</button>
        <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
      </div>
    </div>

    <div class="ops-stat-grid">
      <div class="ops-stat"><span>分配总数</span><b>{{ page.total }}<small>条</small></b></div>
      <div class="ops-stat green"><span>本页已同步</span><b>{{ stats.synced }}<small>条</small></b></div>
      <div class="ops-stat warn"><span>本页待同步</span><b>{{ stats.pending }}<small>条</small></b></div>
      <div class="ops-stat red"><span>本页同步失败</span><b>{{ stats.failed }}<small>条</small></b></div>
    </div>

    <section class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">渠道可售量分配</div></div>
      <div class="panel-body">
        <div class="filter-row" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center">
          <input class="field" style="width:110px" v-model="filters.storeId" placeholder="门店ID" />
          <input class="field" style="width:110px" v-model="filters.skuId" placeholder="SKU ID" />
          <select class="field" style="width:150px" v-model="filters.channel" @change="search">
            <option value="">全部渠道</option>
            <option v-for="c in CHANNELS" :key="c" :value="c">{{ c }}</option>
          </select>
          <select class="field" style="width:140px" v-model="filters.syncStatus" @change="search">
            <option value="">全部同步状态</option>
            <option value="0">待同步</option>
            <option value="1">已同步</option>
            <option value="2">同步失败</option>
          </select>
          <button class="btn btn-primary btn-sm" @click="search">查询</button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>SKU</th><th>门店</th><th>渠道</th><th>分配比例</th><th>可用量</th>
                <th>已分配</th><th>已锁量</th><th>可售量</th><th>同步状态</th><th>最近同步</th>
                <th style="text-align:right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in rows" :key="str(r.id)">
                <td><b>{{ str(r.skuId) }}</b></td>
                <td>{{ str(r.storeId) }}</td>
                <td>{{ str(r.channel) }}</td>
                <td>{{ str(r.allocRatio, '0') }}</td>
                <td>{{ str(r.totalAvailable, '0') }}</td>
                <td>{{ str(r.allocQty, '0') }}</td>
                <td>{{ str(r.lockedQty, '0') }}</td>
                <td>{{ str(r.sellableQty, '0') }}</td>
                <td><span class="tag" :class="syncTone(num(r.syncStatus))">{{ SYNC_STATUS[num(r.syncStatus)] ?? num(r.syncStatus) }}</span></td>
                <td>{{ toDT(r.syncTime) }}</td>
                <td style="text-align:right">
                  <button class="action-link" @click="openSync(r)">同步</button>
                  <button class="action-link" @click="openEdit(r)">编辑</button>
                  <button class="action-link red" @click="removeRow(r)">删除</button>
                </td>
              </tr>
              <tr v-if="loading"><td colspan="11"><div class="table-empty">加载中…</div></td></tr>
              <tr v-if="!loading && !rows.length"><td colspan="11"><div class="table-empty">暂无渠道分配</div></td></tr>
            </tbody>
          </table>
        </div>

        <div class="pager" style="display:flex;justify-content:flex-end;align-items:center;gap:8px;padding:10px 0">
          <span style="color:var(--muted);font-size:12px">共 {{ page.total }} 条</span>
          <button class="btn btn-ghost btn-sm" :disabled="page.current <= 1" @click="goto(page.current - 1)">上一页</button>
          <span style="font-size:12px">{{ page.current }} / {{ page.pages || 1 }}</span>
          <button class="btn btn-ghost btn-sm" :disabled="page.pages > 0 && page.current >= page.pages" @click="goto(page.current + 1)">下一页</button>
        </div>
      </div>
    </section>

    <ModalShell v-if="showForm" :on-close="() => (showForm = false)" width="680px">
      <ModalHead kicker="CHANNEL ALLOC" :title="editingId != null ? '编辑渠道分配' : '新增渠道分配'" :on-close="() => (showForm = false)">
        <template #sub>可售量 = 已分配 − 已锁量，由后端重算；分配比例须在 0~1 之间。</template>
      </ModalHead>
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">SKU ID *</span><input class="field" type="number" v-model.number="form.skuId" /></label>
          <label><span class="field-label">门店ID *</span><input class="field" type="number" v-model.number="form.storeId" /></label>
          <label><span class="field-label">渠道 *</span>
            <select class="field" v-model="form.channel"><option v-for="c in CHANNELS" :key="c" :value="c">{{ c }}</option></select>
          </label>
          <label><span class="field-label">分配比例(0~1) *</span><input class="field" type="number" step="0.0001" v-model.number="form.allocRatio" /></label>
          <label><span class="field-label">可用量快照</span><input class="field" type="number" step="0.001" v-model.number="form.totalAvailable" /></label>
          <label><span class="field-label">分配给本渠道量</span><input class="field" type="number" step="0.001" v-model.number="form.allocQty" /></label>
          <label><span class="field-label">本渠道已锁量</span><input class="field" type="number" step="0.001" v-model.number="form.lockedQty" /></label>
          <label><span class="field-label">保守值下发</span>
            <select class="field" v-model="form.conservativeFlag"><option :value="0">否</option><option :value="1">是</option></select>
          </label>
          <label><span class="field-label">同步状态</span>
            <select class="field" v-model="form.syncStatus"><option :value="0">待同步</option><option :value="1">已同步</option><option :value="2">同步失败</option></select>
          </label>
          <label><span class="field-label">失败原因</span><input class="field" v-model="form.failReason" placeholder="同步失败时填写" /></label>
        </div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="showForm = false">取消</button>
        <button class="btn btn-primary" :disabled="submitting" @click="submit">{{ submitting ? '保存中…' : '保存' }}</button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="showSync" :on-close="() => (showSync = false)" width="520px">
      <ModalHead kicker="SYNC" title="记录同步结果" :on-close="() => (showSync = false)">
        <template #sub>SKU {{ str(syncTarget?.skuId) }} · 门店 {{ str(syncTarget?.storeId) }} · {{ str(syncTarget?.channel) }}</template>
      </ModalHead>
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">同步状态</span>
            <select class="field" v-model.number="syncForm.syncStatus">
              <option :value="1">已同步</option>
              <option :value="2">同步失败</option>
              <option :value="0">待同步</option>
            </select>
          </label>
          <label v-if="syncForm.syncStatus === 2"><span class="field-label">失败原因</span><input class="field" v-model="syncForm.failReason" placeholder="如 平台接口超时" /></label>
        </div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="showSync = false">取消</button>
        <button class="btn btn-primary" :disabled="syncing" @click="submitSync">{{ syncing ? '提交中…' : '提交' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>