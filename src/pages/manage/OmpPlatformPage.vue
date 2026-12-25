<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import {
  listPlatforms, createPlatform, updatePlatform, deletePlatform, updatePlatformSyncStatus, mockPlatformPull,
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
const nowStamp = () => {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

const store = useAppStore()
const loading = ref(false)
const rows = ref<Rec[]>([])
const page = reactive({ current: 1, size: 10, total: 0, pages: 0 })
const filters = reactive<{ keyword: string; status: string }>({ keyword: '', status: '1' })
const SYNC_STATUS: Record<number, string> = { 0: '中断', 1: '正常', 2: '降级' }
const API_TYPES = ['OPEN_API', 'PUSH', 'PULL']
const syncTone = (v: number) => (v === 1 ? 'tag-green' : v === 2 ? 'tag-amber' : 'tag-red')

const doMockPull = async () => {
  try {
    const data = await mockPlatformPull()
    const row = asRecord(data)
    store.showToast(`Mock 拉单成功：${str(row.platformOrderNo)}（SKU ${str(row.skuId)} / ${str(row.amount)} 元）`)
  } catch (e) { store.showToast(`Mock 拉单失败：${(e as Error).message}`, true) }
}

const load = async () => {
  loading.value = true
  try {
    const res = await listPlatforms({
      current: page.current,
      size: page.size,
      keyword: filters.keyword.trim() || undefined,
      status: filters.status === '' ? undefined : Number(filters.status),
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
    store.showToast(`平台档案加载失败：${(e as Error).message}`, true)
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
  enabled: rows.value.filter((r) => num(r.status) === 1).length,
  normal: rows.value.filter((r) => num(r.syncStatus) === 1).length,
  abnormal: rows.value.filter((r) => num(r.syncStatus) !== 1).length,
}))

/* 新增 / 编辑 */
const showForm = ref(false)
const submitting = ref(false)
const editingId = ref<number | string | null>(null)
const blankForm = () => ({
  platformCode: '', platformName: '', apiType: 'OPEN_API', appId: '',
  commissionRate: 0.1, autoAccept: 0, syncStatus: 1, status: 1,
})
const form = reactive<Rec>(blankForm())
const openCreate = () => { editingId.value = null; Object.assign(form, blankForm()); showForm.value = true }
const openEdit = (row: Rec) => {
  editingId.value = str(row.id)
  Object.assign(form, {
    platformCode: str(row.platformCode),
    platformName: str(row.platformName),
    apiType: str(row.apiType, 'OPEN_API'),
    appId: str(row.appId),
    commissionRate: row.commissionRate === null || row.commissionRate === undefined ? 0 : Number(row.commissionRate),
    autoAccept: num(row.autoAccept),
    syncStatus: num(row.syncStatus, 1),
    status: num(row.status, 1),
  })
  showForm.value = true
}
const submit = async () => {
  if (!str(form.platformCode).trim() || !str(form.platformName).trim()) {
    store.showToast('请填写平台编码与名称', true)
    return
  }
  submitting.value = true
  const body: Rec = {
    platformCode: str(form.platformCode).trim(),
    platformName: str(form.platformName).trim(),
    apiType: str(form.apiType, 'OPEN_API'),
    appId: str(form.appId).trim() || undefined,
    commissionRate: form.commissionRate === '' ? undefined : Number(form.commissionRate),
    autoAccept: num(form.autoAccept),
    syncStatus: num(form.syncStatus),
    status: num(form.status),
  }
  try {
    if (editingId.value != null) {
      await updatePlatform(editingId.value, body)
      store.showToast('平台档案已更新')
    } else {
      await createPlatform(body)
      store.showToast('平台档案已创建')
    }
    showForm.value = false
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* 同步状态 / 删除 */
const syncRow = async (row: Rec) => {
  try {
    await updatePlatformSyncStatus(str(row.id), { syncStatus: 1, lastSyncTime: nowStamp() })
    store.showToast('已标记为同步正常')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  }
}
const removeRow = async (row: Rec) => {
  if (!window.confirm(`确认删除平台「${str(row.platformName, str(row.platformCode))}」？`)) return
  try {
    await deletePlatform(str(row.id))
    store.showToast('平台档案已删除')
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
        <p class="eyebrow">OMP · PLATFORM</p>
        <h1 class="page-title">平台管理</h1>
        <p class="page-desc">维护美团、饿了么、抖音等第三方平台档案与对接方式，跟踪接口同步状态。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="doMockPull">Mock拉单</button>
        <button class="btn btn-primary" @click="openCreate"><Icon name="i-plus" />新增平台</button>
        <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
      </div>
    </div>

    <div class="ops-stat-grid">
      <div class="ops-stat"><span>平台总数</span><b>{{ page.total }}<small>个</small></b></div>
      <div class="ops-stat green"><span>本页启用</span><b>{{ stats.enabled }}<small>个</small></b></div>
      <div class="ops-stat green"><span>本页同步正常</span><b>{{ stats.normal }}<small>个</small></b></div>
      <div class="ops-stat warn"><span>本页同步异常</span><b>{{ stats.abnormal }}<small>个</small></b></div>
    </div>

    <section class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">平台档案</div></div>
      <div class="panel-body">
        <div class="filter-row" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center">
          <input class="field" style="width:220px" v-model="filters.keyword" placeholder="平台编码 / 名称" @keyup.enter="search" />
          <select class="field" style="width:140px" v-model="filters.status" @change="search">
            <option value="">全部状态</option>
            <option value="1">启用</option>
            <option value="0">停用</option>
          </select>
          <button class="btn btn-primary btn-sm" @click="search">查询</button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>平台编码</th><th>平台名称</th><th>对接方式</th><th>佣金率</th>
                <th>自动接单</th><th>同步状态</th><th>最近同步</th><th>状态</th>
                <th style="text-align:right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in rows" :key="str(r.id)">
                <td><b>{{ str(r.platformCode) }}</b></td>
                <td>{{ str(r.platformName) }}</td>
                <td>{{ str(r.apiType, '—') }}</td>
                <td>{{ str(r.commissionRate, '0') }}</td>
                <td>{{ num(r.autoAccept) === 1 ? '是' : '否' }}</td>
                <td><span class="tag" :class="syncTone(num(r.syncStatus))">{{ SYNC_STATUS[num(r.syncStatus)] ?? num(r.syncStatus) }}</span></td>
                <td>{{ toDT(r.lastSyncTime) }}</td>
                <td><span class="tag" :class="num(r.status) === 1 ? 'tag-green' : 'tag-soft'">{{ num(r.status) === 1 ? '启用' : '停用' }}</span></td>
                <td style="text-align:right">
                  <button class="action-link" @click="syncRow(r)">同步</button>
                  <button class="action-link" @click="openEdit(r)">编辑</button>
                  <button class="action-link red" @click="removeRow(r)">删除</button>
                </td>
              </tr>
              <tr v-if="loading"><td colspan="9"><div class="table-empty">加载中…</div></td></tr>
              <tr v-if="!loading && !rows.length"><td colspan="9"><div class="table-empty">暂无平台档案</div></td></tr>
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

    <ModalShell v-if="showForm" :on-close="() => (showForm = false)" width="640px">
      <ModalHead kicker="PLATFORM" :title="editingId != null ? '编辑平台档案' : '新增平台档案'" :on-close="() => (showForm = false)">
        <template #sub>填写平台编码、名称与对接方式；同步状态可在列表行内维护。</template>
      </ModalHead>
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">平台编码 *</span><input class="field" v-model="form.platformCode" placeholder="如 MEITUAN / DOUYIN" /></label>
          <label><span class="field-label">平台名称 *</span><input class="field" v-model="form.platformName" placeholder="如 美团" /></label>
          <label><span class="field-label">对接方式</span>
            <select class="field" v-model="form.apiType"><option v-for="t in API_TYPES" :key="t" :value="t">{{ t }}</option></select>
          </label>
          <label><span class="field-label">应用ID</span><input class="field" v-model="form.appId" placeholder="app-xxx-001" /></label>
          <label><span class="field-label">佣金率(0~1)</span><input class="field" type="number" step="0.0001" v-model.number="form.commissionRate" /></label>
          <label><span class="field-label">自动接单</span>
            <select class="field" v-model="form.autoAccept"><option :value="0">否</option><option :value="1">是</option></select>
          </label>
          <label><span class="field-label">同步状态</span>
            <select class="field" v-model="form.syncStatus"><option :value="0">中断</option><option :value="1">正常</option><option :value="2">降级</option></select>
          </label>
          <label><span class="field-label">状态</span>
            <select class="field" v-model="form.status"><option :value="1">启用</option><option :value="0">停用</option></select>
          </label>
        </div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="showForm = false">取消</button>
        <button class="btn btn-primary" :disabled="submitting" @click="submit">{{ submitting ? '保存中…' : '保存' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>