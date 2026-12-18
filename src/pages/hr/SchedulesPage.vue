<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { batchSchedules, copyWeek, listSchedules, listShifts, lockSchedule, publishSchedule } from '@/api/hr'
import type { BatchResult, ScheduleItemCmd, ScheduleStatus, ScheduleVO, ShiftVO } from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const appStore = useAppStore()
const adminStore = useAdminStore()

const pad = (n: number) => String(n).padStart(2, '0')
const ymd = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`

function parseYmd(s: string): Date {
  const [y, m, d] = s.split('-').map(Number)
  return new Date(y || 1970, (m || 1) - 1, d || 1)
}

function addDays(d: Date, n: number): Date {
  const x = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  x.setDate(x.getDate() + n)
  return x
}

function mondayOf(d: Date): Date {
  const x = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  x.setDate(x.getDate() - ((x.getDay() + 6) % 7))
  return x
}

function eachDate(start: string, end: string): string[] {
  const out: string[] = []
  const from = parseYmd(start)
  const to = parseYmd(end)
  let guard = 0
  for (let d = new Date(from); d <= to && guard < 62; d = addDays(d, 1), guard += 1) {
    out.push(ymd(d))
  }
  return out
}

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

const WEEK_LABEL = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const STATUS_LABEL: Record<ScheduleStatus, string> = { 0: '草稿', 1: '已发布', 2: '已锁定' }
const STATUS_TAG: Record<ScheduleStatus, string> = { 0: 'tag-soft', 1: 'tag-green', 2: 'tag-amber' }

const myEmpId = computed(() => appStore.employee.id)
const employees = computed(() => adminStore.employees)

const storeId = computed(() => {
  const own = employees.value.find((e) => e.id === myEmpId.value)?.storeId
  if (own) return own
  const counter = new Map<string, number>()
  for (const e of employees.value) if (e.storeId) counter.set(e.storeId, (counter.get(e.storeId) ?? 0) + 1)
  return Array.from(counter.entries()).sort((a, b) => b[1] - a[1])[0]?.[0] ?? ''
})

const weekStart = ref(ymd(mondayOf(new Date())))
const schedules = ref<ScheduleVO[]>([])
const shifts = ref<ShiftVO[]>([])
const loading = ref(true)
const error = ref('')
const batchOpen = ref(false)
const copyOpen = ref(false)
const copying = ref(false)
const copyFailures = ref<BatchResult['failures']>([])
const cell = ref<ScheduleVO | null>(null)
const acting = ref(false)

const days = computed(() =>
  Array.from({ length: 7 }, (_, i) => {
    const d = addDays(parseYmd(weekStart.value), i)
    return { date: ymd(d), label: WEEK_LABEL[i], short: `${pad(d.getMonth() + 1)}-${pad(d.getDate())}` }
  }),
)

async function load() {
  loading.value = true
  try {
    const [rows, shiftRows] = await Promise.all([
      listSchedules({ storeId: storeId.value || undefined, startDate: weekStart.value, endDate: ymd(addDays(parseYmd(weekStart.value), 6)) }),
      listShifts(storeId.value || undefined),
    ])
    schedules.value = rows
    shifts.value = shiftRows
    error.value = ''
  } catch (e) {
    error.value = errText(e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void adminStore.refresh()
})
watch([storeId, weekStart], () => void load(), { immediate: true })

const grid = computed(() => {
  const m = new Map<string, ScheduleVO>()
  for (const s of schedules.value) if (s.workDate) m.set(`${s.employeeId}|${s.workDate}`, s)
  return m
})

const empRows = computed(() => {
  const m = new Map<string, string>()
  for (const e of employees.value) if (e.status === 1) m.set(e.id, e.empName)
  for (const s of schedules.value) if (!m.has(s.employeeId)) m.set(s.employeeId, s.empName ?? s.employeeId)
  return Array.from(m.entries()).map(([id, name]) => ({ id, name }))
})

const weekRows = computed(() =>
  empRows.value.map((e) => ({
    ...e,
    cells: days.value.map((d) => ({ date: d.date, s: grid.value.get(`${e.id}|${d.date}`) })),
  })),
)

const drafts = computed(() => schedules.value.filter((s) => s.status === 0).length)
const published = computed(() => schedules.value.filter((s) => s.status === 1).length)
const locked = computed(() => schedules.value.filter((s) => s.status === 2).length)

const batchEmpIds = ref<string[]>([])
const batchStart = ref('')
const batchEnd = ref('')
const batchShiftId = ref('')
const batchResult = ref<BatchResult | null>(null)
const batchSaving = ref(false)

function openBatch() {
  batchEmpIds.value = []
  batchStart.value = weekStart.value
  batchEnd.value = ymd(addDays(parseYmd(weekStart.value), 6))
  batchShiftId.value = shifts.value.find((s) => s.status === 1)?.id ?? ''
  batchResult.value = null
  batchOpen.value = true
}

function toggleBatchEmp(id: string) {
  batchEmpIds.value = batchEmpIds.value.includes(id)
    ? batchEmpIds.value.filter((x) => x !== id)
    : [...batchEmpIds.value, id]
}

function toggleAllBatch() {
  batchEmpIds.value = batchEmpIds.value.length === empRows.value.length ? [] : empRows.value.map((e) => e.id)
}

async function submitBatch() {
  if (!storeId.value) {
    appStore.showToast('未识别当前门店，请刷新页面后重试', true)
    return
  }
  if (!batchEmpIds.value.length) {
    appStore.showToast('请至少选择一名员工', true)
    return
  }
  if (!batchShiftId.value) {
    appStore.showToast('请选择班次', true)
    return
  }
  if (batchStart.value > batchEnd.value) {
    appStore.showToast('开始日期不能晚于结束日期', true)
    return
  }
  const dayList = eachDate(batchStart.value, batchEnd.value)
  if (!dayList.length || dayList.length > 31) {
    appStore.showToast('排班日期跨度需在 31 天以内', true)
    return
  }
  const items: ScheduleItemCmd[] = []
  for (const workDate of dayList) for (const employeeId of batchEmpIds.value) items.push({ employeeId, workDate, shiftId: batchShiftId.value })
  batchSaving.value = true
  try {
    const r = await batchSchedules({ storeId: storeId.value, items })
    batchResult.value = r
    if (r.failures.length === 0) {
      appStore.showToast(`批量排班成功 ${r.successCount} 条`)
    } else {
      appStore.showToast(`成功 ${r.successCount} 条，失败 ${r.failures.length} 条`, true)
    }
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    batchSaving.value = false
  }
}

async function doCopy() {
  if (!storeId.value) {
    appStore.showToast('未识别当前门店，请刷新页面后重试', true)
    return
  }
  copying.value = true
  try {
    const r = await copyWeek({
      storeId: storeId.value,
      fromWeekStart: ymd(addDays(parseYmd(weekStart.value), -7)),
      toWeekStart: weekStart.value,
    })
    copyFailures.value = r.failures
    appStore.showToast(
      r.failures.length ? `已复制 ${r.successCount} 条，失败 ${r.failures.length} 条` : `已复制上周排班 ${r.successCount} 条`,
      r.failures.length > 0,
    )
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    copying.value = false
  }
}

async function doAction(kind: 'publish' | 'lock') {
  if (!cell.value) return
  acting.value = true
  try {
    if (kind === 'publish') await publishSchedule(cell.value.id)
    else await lockSchedule(cell.value.id)
    appStore.showToast(kind === 'publish' ? '已发布排班' : '已锁定排班')
    cell.value = null
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    acting.value = false
  }
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">HR · SCHEDULE</p>
        <h1 class="page-title">排班。</h1>
        <p class="page-desc">
          按周给员工落班次：草稿可改，发布后员工可见，锁定后不可再改。支持批量排班与复制上周。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          本周 <b>{{ schedules.length }}</b> 条排班 · 发布 {{ published }}
        </div>
        <template v-if="appStore.can('hr:schedule')">
          <button class="btn btn-ghost" @click="copyOpen = true">
            <Icon name="i-refresh" />
            复制上周
          </button>
          <button class="btn btn-primary" @click="openBatch()">
            <Icon name="i-plus" />
            批量排班
          </button>
        </template>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>本周排班</span>
        <b>{{ schedules.length }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>草稿</span>
        <b>{{ drafts }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>已发布</span>
        <b>{{ published }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>已锁定</span>
        <b>{{ locked }}<small>条</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button class="filter-chip" @click="weekStart = ymd(addDays(parseYmd(weekStart), -7))">上一周</button>
        <button class="filter-chip active" @click="weekStart = ymd(mondayOf(new Date()))">{{ weekStart }} 起 7 天</button>
        <button class="filter-chip" @click="weekStart = ymd(addDays(parseYmd(weekStart), 7))">下一周</button>
      </div>
      <div class="filter-tools">
        <span :style="{ fontSize: '10px', color: 'var(--muted)' }">点击单元格可发布 / 锁定排班</span>
      </div>
    </div>

    <div v-if="copyFailures.length" class="table-wrap" :style="{ marginBottom: '10px' }">
      <div class="table-foot" :style="{ borderTop: 0 }">
        <span>复制上周失败明细</span>
        <span>{{ copyFailures.length }} 条</span>
      </div>
      <table class="data-table dense">
        <thead>
          <tr>
            <th>员工</th>
            <th>日期</th>
            <th>错误码</th>
            <th>原因</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(f, i) in copyFailures" :key="`${f.employeeId}-${f.workDate}-${i}`">
            <td>{{ empRows.find((e) => e.id === f.employeeId)?.name ?? f.employeeId }}</td>
            <td>{{ f.workDate ?? '—' }}</td>
            <td><span class="num">{{ f.code }}</span></td>
            <td>{{ f.message }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" :style="{ minWidth: '1100px' }">
        <thead>
          <tr>
            <th :style="{ width: '140px' }">员工</th>
            <th v-for="d in days" :key="d.date">
              {{ d.label }}
              <span class="sub">{{ d.short }}</span>
            </th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="8"><div class="table-empty">正在加载本周排班…</div></td>
          </tr>
          <tr v-else-if="error">
            <td colspan="8"><div class="table-empty">{{ error }}</div></td>
          </tr>
          <template v-else-if="weekRows.length">
            <tr v-for="row in weekRows" :key="row.id">
              <td>
                <b>{{ row.name }}</b>
                <span class="sub">{{ row.id }}</span>
              </td>
              <td v-for="c in row.cells" :key="c.date">
                <button v-if="c.s" class="action-link" @click="cell = c.s">
                  {{ c.s.shiftName ?? c.s.shiftCode ?? '班次' }}
                  <span :class="'tag ' + STATUS_TAG[c.s.status]" :style="{ marginLeft: '4px' }">
                    {{ STATUS_LABEL[c.s.status] }}
                  </span>
                </button>
                <span v-else class="status-text muted">—</span>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="8"><div class="table-empty">本周还没有排班，试试批量排班或复制上周</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>周视图 · {{ weekStart }} 至 {{ days[6].date }}</span>
        <span>批量失败按 HR_001 / HR_002 / HR_003 返回</span>
      </div>
    </div>

    <ModalShell v-if="batchOpen" :on-close="() => (batchOpen = false)" width="min(760px,100%)">
      <ModalHead
        kicker="SCHEDULE · BATCH"
        title="批量排班"
        sub="为选中的员工在日期区间内逐日排同一班次；失败明细按 HR_001 / HR_002 / HR_003 返回。"
        :on-close="() => (batchOpen = false)"
      />
      <div class="modal-body">
        <div class="form-block">
          <div class="form-cols">
            <div>
              <label class="field-label">开始日期 *</label>
              <input v-model="batchStart" class="field" type="date" />
            </div>
            <div>
              <label class="field-label">结束日期 *</label>
              <input v-model="batchEnd" class="field" type="date" />
            </div>
            <div>
              <label class="field-label">班次 *</label>
              <select v-model="batchShiftId" class="field">
                <option value="">请选择班次</option>
                <option v-for="s in shifts" :key="s.id" :value="s.id">{{ s.shiftName }}（{{ s.startTime }}—{{ s.endTime }}）</option>
              </select>
            </div>
          </div>
          <div>
            <label class="field-label">员工 *（已选 {{ batchEmpIds.length }} 人）</label>
            <div class="tag-row" :style="{ flexWrap: 'wrap', gap: '6px' }">
              <button type="button" class="btn btn-ghost btn-sm" @click="toggleAllBatch()">
                {{ batchEmpIds.length === empRows.length ? '取消全选' : '全选' }}
              </button>
              <button
                v-for="e in empRows"
                :key="e.id"
                type="button"
                :class="'filter-chip ' + (batchEmpIds.includes(e.id) ? 'active' : '')"
                @click="toggleBatchEmp(e.id)"
              >
                {{ e.name }}
              </button>
            </div>
          </div>
          <div v-if="batchResult">
            <label class="field-label">执行结果</label>
            <p :style="{ fontSize: '11px', color: 'var(--muted)' }">
              成功 <b :style="{ color: 'var(--forest)' }">{{ batchResult.successCount }}</b> 条 · 失败
              <b :style="{ color: batchResult.failures.length ? 'var(--red)' : 'var(--muted)' }">{{ batchResult.failures.length }}</b> 条
            </p>
            <div v-if="batchResult.failures.length" class="table-wrap" :style="{ marginTop: '6px' }">
              <table class="data-table dense">
                <thead>
                  <tr>
                    <th>员工</th>
                    <th>日期</th>
                    <th>错误码</th>
                    <th>原因</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="(f, i) in batchResult.failures" :key="`${f.employeeId}-${f.workDate}-${i}`">
                    <td>{{ empRows.find((e) => e.id === f.employeeId)?.name ?? f.employeeId }}</td>
                    <td>{{ f.workDate ?? '—' }}</td>
                    <td><span class="num">{{ f.code }}</span></td>
                    <td>{{ f.message }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
      <ModalFoot note="重复排班或班次不可用时逐条返回失败">
        <button class="btn btn-ghost" :disabled="batchSaving" @click="batchOpen = false">关闭</button>
        <button class="btn btn-primary" :disabled="batchSaving" @click="void submitBatch()">
          {{ batchSaving ? '提交中…' : '提交排班' }}
        </button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="copyOpen" :on-close="() => (copyOpen = false)" width="min(560px,100%)">
      <ModalHead
        kicker="SCHEDULE · COPY"
        title="复制上周排班"
        :sub="`把上一周（${ymd(addDays(parseYmd(weekStart), -7))} 起）的排班复制到本周（${weekStart} 起）。`"
        :on-close="() => (copyOpen = false)"
      />
      <div class="modal-body">
        <p :style="{ fontSize: '11px', color: 'var(--muted)' }">
          冲突日期会逐条返回失败，不影响其余日期落位。复制结果为草稿，需再发布。
        </p>
      </div>
      <ModalFoot note="仅复制未锁定周的排班">
        <button class="btn btn-ghost" :disabled="copying" @click="copyOpen = false">取消</button>
        <button class="btn btn-primary" :disabled="copying" @click="copyOpen = false; void doCopy()">
          {{ copying ? '复制中…' : '确认复制' }}
        </button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="cell" :on-close="() => (cell = null)" width="min(520px,100%)">
      <ModalHead
        kicker="SCHEDULE · DETAIL"
        :title="`${cell.empName ?? cell.employeeId} · ${cell.workDate ?? ''}`"
        :sub="`${cell.shiftName ?? ''} ${cell.startTime}—${cell.endTime}`"
        :on-close="() => (cell = null)"
      />
      <div class="modal-body">
        <div class="kv-grid">
          <div class="kv">
            <span>状态</span>
            <b><span :class="'tag ' + STATUS_TAG[cell.status]">{{ STATUS_LABEL[cell.status] }}</span></b>
          </div>
          <div class="kv">
            <span>发布时刻</span>
            <b class="mono">{{ cell.publishedTime ?? '未发布' }}</b>
          </div>
        </div>
      </div>
      <ModalFoot note="锁定后不可再改">
        <button class="btn btn-ghost" :disabled="acting" @click="cell = null">关闭</button>
        <button
          v-if="appStore.can('hr:schedule') && cell.status === 0"
          class="btn btn-primary"
          :disabled="acting"
          @click="void doAction('publish')"
        >
          发布
        </button>
        <button
          v-if="appStore.can('hr:schedule') && cell.status === 1"
          class="btn btn-primary"
          :disabled="acting"
          @click="void doAction('lock')"
        >
          锁定
        </button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>