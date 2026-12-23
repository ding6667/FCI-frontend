<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import {
  bindShelfPosition,
  disableShelfPosition,
  getShelfPosition,
  listShelfPositions,
  saveShelfPosition,
  unbindShelfPosition,
} from '@/api/biz/art'
import { useAppStore } from '@/store/useAppStore'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
const listOf = (v: unknown, ...keys: string[]): Rec[] => {
  if (Array.isArray(v)) return v as Rec[]
  const r = asRecord(v)
  for (const k of keys) if (Array.isArray(r[k])) return r[k] as Rec[]
  if (Array.isArray(r.records)) return r.records as Rec[]
  if (Array.isArray(r.list)) return r.list as Rec[]
  return []
}
const num = (v: unknown, d = 0) => {
  const n = Number(v)
  return Number.isFinite(n) ? n : d
}
const str = (v: unknown, d = '') => (v === null || v === undefined ? d : String(v))
const fmtTime = (v: unknown) => {
  const s = str(v)
  return s ? s.replace('T', ' ').slice(0, 16) : '—'
}

const store = useAppStore()

const STATUS: Record<number, string> = { 0: '停用', 1: '已绑定', 2: '空位' }
const statusTag = (s: number) => (s === 0 ? 'tag-red' : s === 1 ? 'tag-green' : 'tag-soft')

const loading = ref(false)
const positions = ref<Rec[]>([])
const storeId = ref<string>(String(store.currentStoreId || 1))
const statusFilter = ref<'all' | number>('all')
const keyword = ref('')

const load = async () => {
  loading.value = true
  try {
    positions.value = listOf(await listShelfPositions(Number(storeId.value) || 1))
  } catch (e) {
    positions.value = []
    store.showToast(`陈列位加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}

const list = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return positions.value.filter((p) => {
    const stOK = statusFilter.value === 'all' || num(p.status) === statusFilter.value
    const kwOK =
      !kw ||
      str(p.positionCode).toLowerCase().includes(kw) ||
      str(p.shelfNo).toLowerCase().includes(kw) ||
      str(p.areaCode).toLowerCase().includes(kw) ||
      str(p.skuName).toLowerCase().includes(kw)
    return stOK && kwOK
  })
})

const boundCount = computed(() => list.value.filter((p) => num(p.status) === 1).length)
const emptyCount = computed(() => list.value.filter((p) => num(p.status) === 2).length)
const disabledCount = computed(() => list.value.filter((p) => num(p.status) === 0).length)

/* ---------------- 新增 / 编辑 ---------------- */
const showForm = ref(false)
const form = reactive<Rec>({})

const openForm = async (row?: Rec) => {
  Object.keys(form).forEach((k) => delete form[k])
  if (row) {
    try {
      const vo = asRecord(await getShelfPosition(str(row.id)))
      Object.assign(form, {
        id: num(vo.id, num(row.id)),
        positionCode: str(vo.positionCode),
        areaCode: str(vo.areaCode),
        shelfNo: str(vo.shelfNo),
        layerNo: num(vo.layerNo, 1),
        columnNo: num(vo.columnNo, 1),
        tempZone: str(vo.tempZone),
        capacity: num(vo.capacity),
        skuId: vo.skuId === null || vo.skuId === undefined ? '' : num(vo.skuId),
      })
    } catch (e) {
      store.showToast(`陈列位详情加载失败：${(e as Error).message}`, true)
      return
    }
  } else {
    Object.assign(form, { layerNo: 1, columnNo: 1, tempZone: '风幕柜', capacity: 0 })
  }
  showForm.value = true
}

const submit = async () => {
  if (!str(form.positionCode)) {
    store.showToast('请填写陈列位编码', true)
    return
  }
  if (!str(form.areaCode)) {
    store.showToast('请填写库区/卖区', true)
    return
  }
  if (!str(form.shelfNo)) {
    store.showToast('请填写货架号', true)
    return
  }
  const body: Record<string, unknown> = {
    positionCode: str(form.positionCode),
    areaCode: str(form.areaCode),
    shelfNo: str(form.shelfNo),
    storeId: Number(storeId.value) || 1,
    layerNo: num(form.layerNo, 1),
    columnNo: num(form.columnNo, 1),
  }
  if (num(form.id)) body.id = num(form.id)
  if (str(form.tempZone)) body.tempZone = str(form.tempZone)
  if (form.capacity !== '' && form.capacity !== undefined && form.capacity !== null) {
    body.capacity = num(form.capacity)
  }
  if (str(form.skuId) !== '') body.skuId = num(form.skuId)
  try {
    await saveShelfPosition(body)
    showForm.value = false
    store.showToast('陈列位已保存')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  }
}

/* ---------------- 绑定 ---------------- */
const showBind = ref(false)
const bindTarget = ref<Rec | null>(null)
const bindSkuId = ref('')

const openBind = (row: Rec) => {
  bindTarget.value = row
  bindSkuId.value = ''
  showBind.value = true
}

const submitBind = async () => {
  if (!bindTarget.value) return
  if (!num(bindSkuId.value)) {
    store.showToast('请填写 SKU ID', true)
    return
  }
  try {
    await bindShelfPosition(str(bindTarget.value.id), num(bindSkuId.value))
    showBind.value = false
    store.showToast('已绑定 SKU')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  }
}

/* ---------------- 解绑 / 停用 ---------------- */
const doUnbind = async (row: Rec) => {
  try {
    await unbindShelfPosition(str(row.id))
    store.showToast('已解绑 SKU')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  }
}

const doDisable = async (row: Rec) => {
  try {
    await disableShelfPosition(str(row.id))
    store.showToast('陈列位已停用')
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
        <p class="eyebrow">SHELF POSITIONS · BR-11</p>
        <h1 class="page-title">陈列管理</h1>
        <p class="page-desc">
          维护卖区陈列位，绑定 SKU 后即为「已绑定」；解绑回到「空位」，停用须先解绑。编码全局唯一。
        </p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
        <button class="btn btn-primary" @click="openForm()"><Icon name="i-plus" />新增陈列位</button>
      </div>
    </div>

    <div class="ops-stat-grid">
      <div class="ops-stat">
        <span>陈列位</span>
        <b>{{ list.length }}<small>个</small></b>
      </div>
      <div class="ops-stat green">
        <span>已绑定</span>
        <b>{{ boundCount }}<small>个</small></b>
      </div>
      <div class="ops-stat warn">
        <span>空位</span>
        <b>{{ emptyCount }}<small>个</small></b>
      </div>
      <div class="ops-stat red">
        <span>停用</span>
        <b>{{ disabledCount }}<small>个</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <input class="field" style="width: 120px" type="number" v-model="storeId" @keydown.enter="load" />
        <select class="field" style="width: 140px" v-model="statusFilter">
          <option :value="'all'">全部状态</option>
          <option :value="0">停用</option>
          <option :value="1">已绑定</option>
          <option :value="2">空位</option>
        </select>
        <div class="search-field" style="width: 220px">
          <Icon name="i-search" />
          <input class="field" placeholder="搜索编码 / 货架 / SKU" v-model="keyword" />
        </div>
        <button class="btn btn-ghost btn-sm" @click="load">按门店查询</button>
      </div>
      <div class="filter-tools">
        <span class="sub">当前门店 {{ storeId }} · {{ store.storeName }}</span>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table" style="min-width: 1040px">
        <thead>
          <tr>
            <th>陈列位编码</th>
            <th>库区 / 货架</th>
            <th>层 / 列</th>
            <th>温区</th>
            <th>容量 kg</th>
            <th>绑定 SKU</th>
            <th>状态</th>
            <th>绑定时间</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="list.length">
            <tr v-for="p in list" :key="str(p.id)">
              <td><span class="num">{{ str(p.positionCode) }}</span></td>
              <td>
                <b>{{ str(p.areaCode) }}</b>
                <span class="sub">{{ str(p.shelfNo) }}</span>
              </td>
              <td><span class="num">{{ num(p.layerNo) }} / {{ num(p.columnNo) }}</span></td>
              <td>{{ str(p.tempZone, '—') }}</td>
              <td><span class="num">{{ num(p.capacity) }}</span></td>
              <td>
                <template v-if="num(p.skuId)">#{{ num(p.skuId) }} {{ str(p.skuName) }}</template>
                <span v-else class="sub">空位</span>
              </td>
              <td><span :class="['tag', statusTag(num(p.status))]">{{ STATUS[num(p.status)] ?? num(p.status) }}</span></td>
              <td><span class="num" style="font-size: 9.5px">{{ fmtTime(p.bindTime) }}</span></td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="openForm(p)">编辑</button>
                  <button v-if="num(p.status) !== 0" class="action-link" @click="openBind(p)">绑定</button>
                  <button v-if="num(p.skuId)" class="action-link warn" @click="doUnbind(p)">解绑</button>
                  <button v-if="!num(p.skuId) && num(p.status) !== 0" class="action-link red" @click="doDisable(p)">
                    停用
                  </button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td :colspan="9">
              <div class="table-empty">{{ loading ? '加载中…' : '该门店暂无陈列位' }}</div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ list.length }}</b> 个陈列位</span>
        <span>停用前须先解绑 SKU；绑定已下架 SKU 会被拒绝</span>
      </div>
    </div>

    <!-- 新增 / 编辑 -->
    <ModalShell v-if="showForm" :on-close="() => (showForm = false)" width="min(660px,100%)">
      <ModalHead
        kicker="SHELF POSITION"
        :title="num(form.id) ? '编辑陈列位' : '新增陈列位'"
        :sub="`门店 ${storeId}`"
        :on-close="() => (showForm = false)"
      />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">陈列位编码</span><input class="field" v-model="form.positionCode" /></label>
          <label><span class="field-label">库区 / 卖区</span><input class="field" v-model="form.areaCode" /></label>
          <label><span class="field-label">货架号</span><input class="field" v-model="form.shelfNo" /></label>
          <label><span class="field-label">温区</span><input class="field" v-model="form.tempZone" /></label>
          <label><span class="field-label">层号</span><input class="field" type="number" v-model.number="form.layerNo" /></label>
          <label><span class="field-label">列号</span><input class="field" type="number" v-model.number="form.columnNo" /></label>
          <label><span class="field-label">标准陈列量 kg</span><input class="field" type="number" v-model.number="form.capacity" /></label>
          <label>
            <span class="field-label">绑定 SKU ID（选填）</span>
            <input class="field" type="number" v-model.number="form.skuId" />
          </label>
        </div>
      </div>
      <ModalFoot note="编码全局唯一；绑定 SKU 后状态置为已绑定">
        <button class="btn btn-ghost" @click="showForm = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" @click="submit">保存</button>
      </ModalFoot>
    </ModalShell>

    <!-- 绑定 SKU -->
    <ModalShell v-if="showBind" :on-close="() => (showBind = false)" width="min(460px,100%)">
      <ModalHead
        kicker="BIND SKU"
        title="绑定 SKU"
        :sub="`陈列位 ${str(bindTarget?.positionCode)}`"
        :on-close="() => (showBind = false)"
      />
      <div class="modal-body">
        <label>
          <span class="field-label">SKU ID</span>
          <input class="field" type="number" v-model="bindSkuId" />
        </label>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="showBind = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" @click="submitBind">确认绑定</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>