<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { getWasteRecord, listWasteRecords, recordWaste } from '@/api/biz/stk'
import { money } from '@/lib/format'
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
const pad = (n: number) => String(n).padStart(2, '0')
const nowDateTime = () => {
  const d = new Date()
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}
const fmtTime = (v: unknown) => {
  const s = str(v)
  return s ? s.replace('T', ' ').slice(0, 16) : '—'
}

const store = useAppStore()

const WASTE_TYPE: Record<number, string> = {
  1: '报损',
  2: '折价转制果切',
  3: '过期下架',
  4: '运损',
  5: '盘点损失',
  6: '试吃',
}
const HANDLE_STATUS: Record<number, string> = { 0: '待处理', 1: '已下账', 2: '已转制', 3: '已索赔' }
const REASON: Record<string, string> = { ROT: '腐烂', CRUSH: '挤压', EXPIRED: '过期', MISMATCH: '账实不符' }
const TYPE_OPTIONS = [1, 2, 3, 4, 5, 6]

const loading = ref(false)
const records = ref<Rec[]>([])
const wasteType = ref<'all' | number>('all')
const dateFilter = ref('')

const storeId = computed(() => Number(store.currentStoreId) || 1)
const operatorEmpId = computed(() => Number(store.employee.id))

const load = async () => {
  loading.value = true
  try {
    if (wasteType.value === 'all') {
      // 后端 list 的 wasteType 参数带 defaultValue=1，不显式传只会返回「报损」类型；
      // 为展示全部类型，这里并发拉取 1..6 再按 id 去重合并。
      const results = await Promise.all(
        TYPE_OPTIONS.map((t) =>
          listWasteRecords({ storeId: storeId.value, wasteType: t }).catch(() => [] as unknown),
        ),
      )
      const merged = new Map<string, Rec>()
      for (const r of results) for (const row of listOf(r)) merged.set(str(row.id), row)
      records.value = Array.from(merged.values())
    } else {
      records.value = listOf(await listWasteRecords({ storeId: storeId.value, wasteType: wasteType.value }))
    }
    records.value = [...records.value].sort((a, b) => (str(a.occurTime) < str(b.occurTime) ? 1 : -1))
  } catch (e) {
    records.value = []
    store.showToast(`报损记录加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}

const list = computed(() => {
  const d = dateFilter.value.trim()
  if (!d) return records.value
  return records.value.filter((r) => fmtTime(r.occurTime).slice(0, 10) === d)
})

const totalAmount = computed(() => list.value.reduce((s, r) => s + num(r.wasteAmount), 0))
const pendingCount = computed(() => list.value.filter((r) => num(r.handleStatus) === 0).length)
const doneCount = computed(() => list.value.filter((r) => num(r.handleStatus) === 1).length)

const statusTag = (s: number) => (s === 0 ? 'tag-amber' : s === 1 ? 'tag-green' : 'tag-soft')
const typeTag = (t: number) => (t === 1 ? 'tag-red' : t === 2 ? 'tag-orange' : 'tag-soft')

/* ---------------- 新增报损 ---------------- */
const showForm = ref(false)
const form = reactive<Rec>({})

const openForm = () => {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, {
    wasteNo: `WS${Date.now()}`,
    wasteType: 1,
    wasteQty: 1,
    reasonCode: 'ROT',
    occurTime: nowDateTime().replace(' ', 'T').slice(0, 16),
  })
  showForm.value = true
}

const submit = async () => {
  if (!num(form.skuId) || !num(form.batchId)) {
    store.showToast('请填写 SKU ID 与批次 ID', true)
    return
  }
  if (!num(form.wasteQty) || num(form.wasteQty) <= 0) {
    store.showToast('损耗数量必须大于 0', true)
    return
  }
  if (!operatorEmpId.value) {
    store.showToast('未获取到经办人，请重新登录后重试', true)
    return
  }
  const occur = str(form.occurTime).replace('T', ' ')
  const occurTime = occur.length === 16 ? `${occur}:00` : occur
  const body: Record<string, unknown> = {
    wasteNo: str(form.wasteNo) || `WS${Date.now()}`,
    storeId: storeId.value,
    skuId: num(form.skuId),
    batchId: num(form.batchId),
    wasteType: num(form.wasteType, 1),
    wasteQty: num(form.wasteQty),
    reasonCode: str(form.reasonCode) || undefined,
    operatorEmpId: operatorEmpId.value,
    occurTime,
  }
  if (num(form.targetSkuId)) body.targetSkuId = num(form.targetSkuId)
  if (num(form.netWeight)) body.netWeight = num(form.netWeight)
  if (str(form.evidenceUrl)) body.evidenceUrl = str(form.evidenceUrl)
  if (num(form.approvalId)) body.approvalId = num(form.approvalId)
  if (str(form.approvalNo)) body.approvalNo = str(form.approvalNo)
  try {
    await recordWaste(body)
    showForm.value = false
    store.showToast('报损单已提交')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  }
}

/* ---------------- 详情 ---------------- */
const detail = ref<Rec | null>(null)
const d = computed<Rec>(() => detail.value ?? {})
const openDetail = async (row: Rec) => {
  try {
    const vo = asRecord(await getWasteRecord(str(row.id)))
    detail.value = Object.keys(vo).length ? vo : row
  } catch (e) {
    store.showToast(`详情加载失败：${(e as Error).message}`, true)
  }
}

onMounted(load)
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">WASTE RECORDS · BR-05 / BR-14</p>
        <h1 class="page-title">报损登记</h1>
        <p class="page-desc">
          记录报损与折价转制果切，提交时同步扣减批次可售量；损耗金额按批次成本折算，进入 BI 损耗率分子。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">当前门店 <b>{{ storeId }} · {{ store.storeName }}</b></div>
        <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
        <button class="btn btn-primary" @click="openForm"><Icon name="i-plus" />新增报损</button>
      </div>
    </div>

    <div class="ops-stat-grid">
      <div class="ops-stat">
        <span>报损记录</span>
        <b>{{ list.length }}<small>条</small></b>
      </div>
      <div class="ops-stat red">
        <span>损耗金额</span>
        <b>¥{{ money(totalAmount) }}</b>
      </div>
      <div class="ops-stat warn">
        <span>待处理</span>
        <b>{{ pendingCount }}<small>条</small></b>
      </div>
      <div class="ops-stat green">
        <span>已下账</span>
        <b>{{ doneCount }}<small>条</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <select class="field" style="width: 168px" v-model="wasteType" @change="load">
          <option :value="'all'">全部类型</option>
          <option v-for="t in TYPE_OPTIONS" :key="t" :value="t">{{ t }} · {{ WASTE_TYPE[t] }}</option>
        </select>
        <input class="field" style="width: 170px" type="date" v-model="dateFilter" />
        <button class="btn btn-ghost btn-sm" @click="load">查询</button>
        <button class="btn btn-ghost btn-sm" @click="dateFilter = ''">重置日期</button>
      </div>
      <div class="filter-tools">
        <span class="sub">按门店 / 发生日期筛选</span>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table" style="min-width: 1080px">
        <thead>
          <tr>
            <th>报损单号</th>
            <th>批次 / SKU</th>
            <th>类型</th>
            <th>损耗数量</th>
            <th>原因</th>
            <th>损耗金额</th>
            <th>审批单</th>
            <th>处置状态</th>
            <th>发生时间</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="list.length">
            <tr v-for="r in list" :key="str(r.id)">
              <td><span class="num">{{ str(r.wasteNo) }}</span></td>
              <td>
                <b>批次 #{{ num(r.batchId) }}</b>
                <span class="sub">SKU #{{ num(r.skuId) }}</span>
              </td>
              <td><span :class="['tag', typeTag(num(r.wasteType))]">{{ WASTE_TYPE[num(r.wasteType)] ?? num(r.wasteType) }}</span></td>
              <td><span class="num">{{ num(r.wasteQty) }}</span></td>
              <td>
                {{ REASON[str(r.reasonCode)] ?? (str(r.reasonCode) || '—') }}
              </td>
              <td><span class="num">¥{{ money(num(r.wasteAmount)) }}</span></td>
              <td><span class="num">{{ num(r.approvalId) ? `#${num(r.approvalId)}` : '—' }}</span></td>
              <td>
                <span :class="['tag', statusTag(num(r.handleStatus))]">{{ HANDLE_STATUS[num(r.handleStatus)] ?? num(r.handleStatus) }}</span>
              </td>
              <td><span class="num" style="font-size: 9.5px">{{ fmtTime(r.occurTime) }}</span></td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="openDetail(r)">详情</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td :colspan="10">
              <div class="table-empty">{{ loading ? '加载中…' : '当前筛选条件下没有报损记录' }}</div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ list.length }}</b> 条 · 按发生时间倒序</span>
        <span>报损提交即扣减批次可售量，损耗金额按批次成本折算</span>
      </div>
    </div>

    <!-- 新增报损 -->
    <ModalShell v-if="showForm" :on-close="() => (showForm = false)" width="min(680px,100%)">
      <ModalHead
        kicker="CREATE WASTE RECORD"
        title="新增报损单"
        :sub="`门店 ${storeId} · 经办人 ${store.employee.name || operatorEmpId || '—'}`"
        :on-close="() => (showForm = false)"
      />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">报损单号</span><input class="field" v-model="form.wasteNo" /></label>
          <label>
            <span class="field-label">类型</span>
            <select class="field" v-model.number="form.wasteType">
              <option v-for="t in TYPE_OPTIONS" :key="t" :value="t">{{ t }} · {{ WASTE_TYPE[t] }}</option>
            </select>
          </label>
          <label><span class="field-label">原 SKU ID</span><input class="field" type="number" v-model.number="form.skuId" /></label>
          <label><span class="field-label">批次 ID</span><input class="field" type="number" v-model.number="form.batchId" /></label>
          <label><span class="field-label">转制产出 SKU（选填）</span><input class="field" type="number" v-model.number="form.targetSkuId" /></label>
          <label><span class="field-label">损耗数量</span><input class="field" type="number" v-model.number="form.wasteQty" /></label>
          <label><span class="field-label">损耗净重 kg（选填）</span><input class="field" type="number" v-model.number="form.netWeight" /></label>
          <label>
            <span class="field-label">原因码</span>
            <select class="field" v-model="form.reasonCode">
              <option value="ROT">ROT · 腐烂</option>
              <option value="CRUSH">CRUSH · 挤压</option>
              <option value="EXPIRED">EXPIRED · 过期</option>
              <option value="MISMATCH">MISMATCH · 账实不符</option>
            </select>
          </label>
          <label><span class="field-label">审批单 ID（选填）</span><input class="field" type="number" v-model.number="form.approvalId" /></label>
          <label><span class="field-label">审批单号（选填）</span><input class="field" v-model="form.approvalNo" /></label>
          <label class="full"><span class="field-label">照片凭证（选填）</span><input class="field" v-model="form.evidenceUrl" /></label>
          <label class="full"><span class="field-label">发生时间</span><input class="field" type="datetime-local" v-model="form.occurTime" /></label>
        </div>
      </div>
      <ModalFoot note="审批单 ID 与审批单号二选一，优先审批单 ID">
        <button class="btn btn-ghost" @click="showForm = false">取消</button>
        <button class="btn btn-primary" style="margin-left: 8px" @click="submit">提交报损</button>
      </ModalFoot>
    </ModalShell>

    <!-- 详情 -->
    <ModalShell v-if="detail" :on-close="() => (detail = null)" width="min(660px,100%)">
      <ModalHead kicker="WASTE RECORD" :title="str(d.wasteNo, '报损详情')" :on-close="() => (detail = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">类型</span><span>{{ WASTE_TYPE[num(d.wasteType)] ?? num(d.wasteType) }}</span></label>
          <label><span class="field-label">处置状态</span><span>{{ HANDLE_STATUS[num(d.handleStatus)] ?? num(d.handleStatus) }}</span></label>
          <label><span class="field-label">门店 ID</span><span>{{ num(d.storeId) }}</span></label>
          <label><span class="field-label">批次 ID</span><span>{{ num(d.batchId) }}</span></label>
          <label><span class="field-label">SKU ID</span><span>{{ num(d.skuId) }}</span></label>
          <label><span class="field-label">转制产出 SKU</span><span>{{ num(d.targetSkuId) || '—' }}</span></label>
          <label><span class="field-label">损耗数量</span><span>{{ num(d.wasteQty) }}</span></label>
          <label><span class="field-label">损耗净重 kg</span><span>{{ num(d.netWeight) || '—' }}</span></label>
          <label><span class="field-label">批次成本</span><span>¥{{ money(num(d.unitCost)) }}</span></label>
          <label><span class="field-label">损耗金额</span><span>¥{{ money(num(d.wasteAmount)) }}</span></label>
          <label><span class="field-label">原因</span><span>{{ REASON[str(d.reasonCode)] ?? (str(d.reasonCode) || '—') }}</span></label>
          <label><span class="field-label">照片凭证</span><span>{{ str(d.evidenceUrl, '—') }}</span></label>
          <label><span class="field-label">审批单</span><span>{{ num(d.approvalId) ? `#${num(d.approvalId)}` : '—' }}</span></label>
          <label><span class="field-label">经办人</span><span>{{ num(d.operatorEmpId) || '—' }}</span></label>
          <label><span class="field-label">发生时间</span><span>{{ fmtTime(d.occurTime) }}</span></label>
          <label><span class="field-label">创建时间</span><span>{{ fmtTime(d.createTime) }}</span></label>
        </div>
      </div>
      <ModalFoot>
        <button class="btn btn-primary" @click="detail = null">关闭</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>