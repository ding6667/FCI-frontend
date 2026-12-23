<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalHead, ModalFoot } from '@/components/ModalShell.vue'
import { listStores, createStore, updateStore, deleteStore, getStore } from '@/api/biz/store'
import { useAppStore } from '@/store/useAppStore'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
/** 兼容 PageResult.records 与 list/rows/content 及裸数组 */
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
const str = (v: unknown, d = '') => (v === null || v === undefined ? d : String(v))
const numOrUndef = (v: unknown) => (v === '' || v === null || v === undefined ? undefined : Number(v))

const STORE_TYPE: Record<number, string> = { 1: '直营', 2: '加盟', 3: '前置仓' }
const STATUS: Record<number, string> = { 0: '停业', 1: '营业', 2: '筹备中' }
const statusTone = (s: number) => (s === 1 ? 'tag-green' : s === 2 ? 'tag-amber' : 'tag-red')

const store = useAppStore()
const loading = ref(false)
const rows = ref<Rec[]>([])
const total = ref(0)
const paging = reactive({ current: 1, size: 50 })
const keyword = ref('')
const region = ref('')
const status = ref('')

const load = async () => {
  loading.value = true
  try {
    const data = await listStores({
      keyword: keyword.value.trim() || undefined,
      region: region.value.trim() || undefined,
      status: status.value === '' ? undefined : Number(status.value),
      current: paging.current,
      size: paging.size,
    })
    rows.value = listOf(data)
    total.value = num(asRecord(data).total, rows.value.length)
  } catch (e) {
    rows.value = []
    total.value = 0
    store.showToast(`门店列表加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}

const pages = computed(() => Math.max(1, Math.ceil(total.value / paging.size)))
const go = (next: number) => {
  if (next < 1 || next > pages.value || loading.value) return
  paging.current = next
  void load()
}
const resetFilter = () => {
  keyword.value = ''
  region.value = ''
  status.value = ''
  paging.current = 1
  void load()
}

const stats = computed(() => {
  const page = rows.value
  return {
    total: total.value,
    open: page.filter((r) => num(r.status) === 1).length,
    prep: page.filter((r) => num(r.status) === 2).length,
    closed: page.filter((r) => num(r.status) === 0).length,
  }
})

/* ───────── 新增 / 编辑 ───────── */
const showForm = ref(false)
const editing = ref('')
const form = reactive<Rec>({})
const resetForm = () =>
  Object.assign(form, {
    storeCode: '',
    storeName: '',
    region: '华南',
    address: '',
    longitude: '',
    latitude: '',
    contactPhone: '',
    storeType: 1,
    areaM2: '',
    businessHours: '07:30-22:00',
    openDate: '',
    managerEmpId: '',
    supportsDelivery: 1,
    supportsPickup: 1,
    status: 1,
  })
const openCreate = () => {
  resetForm()
  editing.value = ''
  showForm.value = true
}
const openEdit = (row: Rec) => {
  resetForm()
  Object.assign(form, {
    storeCode: str(row.storeCode),
    storeName: str(row.storeName),
    region: str(row.region),
    address: str(row.address),
    longitude: str(row.longitude),
    latitude: str(row.latitude),
    contactPhone: str(row.contactPhone),
    storeType: num(row.storeType, 1),
    areaM2: str(row.areaM2),
    businessHours: str(row.businessHours),
    openDate: str(row.openDate).slice(0, 10),
    managerEmpId: str(row.managerEmpId),
    supportsDelivery: num(row.supportsDelivery, 1),
    supportsPickup: num(row.supportsPickup, 1),
    status: num(row.status, 1),
  })
  editing.value = str(row.id)
  showForm.value = true
}
const submitting = ref(false)
const submitForm = async () => {
  if (!str(form.storeCode).trim() || !str(form.storeName).trim() || !str(form.region).trim() || !str(form.address).trim()) {
    store.showToast('门店编码 / 名称 / 区域 / 地址为必填项', true)
    return
  }
  const body: Rec = {
    storeCode: str(form.storeCode).trim(),
    storeName: str(form.storeName).trim(),
    region: str(form.region).trim(),
    address: str(form.address).trim(),
    longitude: numOrUndef(form.longitude),
    latitude: numOrUndef(form.latitude),
    contactPhone: str(form.contactPhone).trim() || undefined,
    storeType: num(form.storeType, 1),
    areaM2: numOrUndef(form.areaM2),
    businessHours: str(form.businessHours).trim() || undefined,
    openDate: str(form.openDate).trim() || undefined,
    managerEmpId: numOrUndef(form.managerEmpId),
    supportsDelivery: num(form.supportsDelivery, 1),
    supportsPickup: num(form.supportsPickup, 1),
    status: num(form.status, 1),
  }
  submitting.value = true
  try {
    if (editing.value) {
      await updateStore(editing.value, body)
      store.showToast('门店已更新')
    } else {
      await createStore(body)
      store.showToast('门店已创建')
    }
    showForm.value = false
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    submitting.value = false
  }
}

/* ───────── 详情 / 删除 ───────── */
const detail = ref<Rec | null>(null)
const openDetail = async (row: Rec) => {
  try {
    detail.value = asRecord(await getStore(str(row.id)))
  } catch (e) {
    store.showToast(`门店详情加载失败：${(e as Error).message}`, true)
  }
}
const removing = ref('')
const remove = async (row: Rec) => {
  if (!window.confirm(`确认删除门店「${str(row.storeName)}」（${str(row.storeCode)}）？该操作为软删除。`)) return
  removing.value = str(row.id)
  try {
    await deleteStore(str(row.id))
    store.showToast('门店已删除')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    removing.value = ''
  }
}

onMounted(load)
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">STORE · 门店档案</p>
        <h1 class="page-title">门店档案</h1>
        <p class="page-desc">维护门店编码、区域、营业信息与配置；支持分页检索、建档、变更与软删除。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="resetFilter"><Icon name="i-refresh" />刷新</button>
        <button class="btn btn-primary" @click="openCreate"><Icon name="i-plus" />新增门店</button>
      </div>
    </div>

    <div class="stock-stat-grid">
      <div class="stock-stat">
        <div class="ss-icon"><Icon name="i-shield" /></div>
        <div><b>{{ stats.total }}</b><span>门店总数</span></div>
      </div>
      <div class="stock-stat">
        <div class="ss-icon"><Icon name="i-check" /></div>
        <div><b>{{ stats.open }}</b><span>营业中</span></div>
      </div>
      <div class="stock-stat amber">
        <div class="ss-icon"><Icon name="i-clock" /></div>
        <div><b>{{ stats.prep }}</b><span>筹备中</span></div>
      </div>
      <div class="stock-stat red">
        <div class="ss-icon"><Icon name="i-warn" /></div>
        <div><b>{{ stats.closed }}</b><span>停业</span></div>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-tools">
        <div class="search-field" :style="{ width: '230px' }">
          <Icon name="i-search" />
          <input class="field" placeholder="门店编码 / 名称" v-model="keyword" @keyup.enter="paging.current = 1; load()" />
        </div>
        <input class="field" style="width: 130px" placeholder="区域如 华南" v-model="region" />
        <select class="field" style="width: 130px" v-model="status">
          <option value="">全部状态</option>
          <option value="0">停业</option>
          <option value="1">营业</option>
          <option value="2">筹备中</option>
        </select>
        <button class="btn btn-ghost btn-sm" @click="paging.current = 1; load()">筛选</button>
      </div>
      <span class="sub">统计基于当前筛选结果（共 {{ total }} 家）</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>门店编码</th>
            <th>门店名称</th>
            <th>区域</th>
            <th>联系方式</th>
            <th>类型</th>
            <th>营业时段</th>
            <th>状态</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="rows.length">
            <tr v-for="row in rows" :key="str(row.id)">
              <td><b>{{ str(row.storeCode) }}</b></td>
              <td>
                <div>{{ str(row.storeName) }}</div>
                <span class="sub">{{ str(row.address, '—') }}</span>
              </td>
              <td>{{ str(row.region, '—') }}</td>
              <td>{{ str(row.contactPhone, '—') }}</td>
              <td>{{ STORE_TYPE[num(row.storeType)] ?? '—' }}</td>
              <td>{{ str(row.businessHours, '—') }}</td>
              <td><span :class="['tag', statusTone(num(row.status))]">{{ STATUS[num(row.status)] ?? num(row.status) }}</span></td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="openDetail(row)">详情</button>
                  <button class="action-link" @click="openEdit(row)">编辑</button>
                  <button class="action-link" :disabled="removing === str(row.id)" @click="remove(row)">删除</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="8"><div class="table-empty">{{ loading ? '加载中…' : '暂无门店档案' }}</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ total }}</b> 条 · 第 {{ paging.current }} / {{ pages }} 页</span>
        <span style="display: inline-flex; gap: 8px">
          <button
            class="btn btn-ghost btn-sm"
            :disabled="paging.current <= 1 || loading"
            @click="go(paging.current - 1)"
          >上一页</button>
          <button
            class="btn btn-ghost btn-sm"
            :disabled="paging.current >= pages || loading"
            @click="go(paging.current + 1)"
          >下一页</button>
        </span>
      </div>
    </div>

    <ModalShell v-if="showForm" :on-close="() => (showForm = false)" width="760px">
      <ModalHead
        kicker="STORE PROFILE"
        :title="editing ? '编辑门店' : '新增门店'"
        :sub="editing ? `门店ID ${editing}` : '门店编码全局唯一'"
        :on-close="() => (showForm = false)"
      />
      <div style="padding: 16px 20px 4px">
        <div class="form-grid">
          <label><span class="field-label">门店编码 *</span><input class="field" v-model="form.storeCode" /></label>
          <label><span class="field-label">门店名称 *</span><input class="field" v-model="form.storeName" /></label>
          <label><span class="field-label">所属区域 *</span><input class="field" v-model="form.region" /></label>
          <label><span class="field-label">联系电话</span><input class="field" v-model="form.contactPhone" /></label>
          <label class="full"><span class="field-label">门店地址 *</span><input class="field" v-model="form.address" /></label>
          <label>
            <span class="field-label">门店类型</span>
            <select class="field" v-model.number="form.storeType">
              <option :value="1">直营</option>
              <option :value="2">加盟</option>
              <option :value="3">前置仓</option>
            </select>
          </label>
          <label><span class="field-label">营业面积（㎡）</span><input class="field" type="number" v-model="form.areaM2" /></label>
          <label><span class="field-label">经度</span><input class="field" type="number" v-model="form.longitude" /></label>
          <label><span class="field-label">纬度</span><input class="field" type="number" v-model="form.latitude" /></label>
          <label><span class="field-label">营业时段</span><input class="field" v-model="form.businessHours" /></label>
          <label><span class="field-label">开业日期</span><input class="field" type="date" v-model="form.openDate" /></label>
          <label><span class="field-label">店长员工ID</span><input class="field" type="number" v-model="form.managerEmpId" /></label>
          <label>
            <span class="field-label">支持配送</span>
            <select class="field" v-model.number="form.supportsDelivery"><option :value="1">是</option><option :value="0">否</option></select>
          </label>
          <label>
            <span class="field-label">支持自提</span>
            <select class="field" v-model.number="form.supportsPickup"><option :value="1">是</option><option :value="0">否</option></select>
          </label>
          <label>
            <span class="field-label">状态</span>
            <select class="field" v-model.number="form.status">
              <option :value="0">停业</option>
              <option :value="1">营业</option>
              <option :value="2">筹备中</option>
            </select>
          </label>
        </div>
      </div>
      <ModalFoot :note="editing ? '变更将覆盖门店全字段' : '带 * 为必填项'">
        <button class="btn btn-ghost" @click="showForm = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" :disabled="submitting" @click="submitForm">{{ submitting ? '保存中…' : '保存' }}</button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="detail" :on-close="() => (detail = null)" width="640px">
      <ModalHead kicker="STORE DETAIL" :title="str(detail.storeName)" :sub="`ID ${str(detail.id)}`" :on-close="() => (detail = null)" />
      <div style="padding: 16px 20px">
        <div class="form-grid">
          <label><span class="field-label">门店编码</span><div>{{ str(detail.storeCode, '—') }}</div></label>
          <label><span class="field-label">所属区域</span><div>{{ str(detail.region, '—') }}</div></label>
          <label class="full"><span class="field-label">门店地址</span><div>{{ str(detail.address, '—') }}</div></label>
          <label><span class="field-label">联系电话</span><div>{{ str(detail.contactPhone, '—') }}</div></label>
          <label><span class="field-label">门店类型</span><div>{{ STORE_TYPE[num(detail.storeType)] ?? '—' }}</div></label>
          <label><span class="field-label">营业面积</span><div>{{ str(detail.areaM2, '—') }} ㎡</div></label>
          <label><span class="field-label">营业时段</span><div>{{ str(detail.businessHours, '—') }}</div></label>
          <label><span class="field-label">开业日期</span><div>{{ str(detail.openDate, '—') }}</div></label>
          <label><span class="field-label">店长员工ID</span><div>{{ str(detail.managerEmpId, '—') }}</div></label>
          <label><span class="field-label">经度 / 纬度</span><div>{{ str(detail.longitude, '—') }} / {{ str(detail.latitude, '—') }}</div></label>
          <label><span class="field-label">支持配送 / 自提</span><div>{{ num(detail.supportsDelivery) === 1 ? '配送' : '不配送' }} · {{ num(detail.supportsPickup) === 1 ? '自提' : '不自提' }}</div></label>
          <label><span class="field-label">状态</span><div><span :class="['tag', statusTone(num(detail.status))]">{{ STATUS[num(detail.status)] ?? num(detail.status) }}</span></div></label>
        </div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="detail = null">关闭</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>