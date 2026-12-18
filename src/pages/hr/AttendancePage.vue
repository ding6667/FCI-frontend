<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { attendancePage, attendanceSummary, fixAttendance, importAttendance, patchAttendance } from '@/api/hr'
import type {
  ApiPage,
  AttendanceImportItem,
  AttendanceImportResult,
  AttendanceSummaryVO,
  AttendanceVO,
} from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const appStore = useAppStore()
const adminStore = useAdminStore()

const pad = (n: number) => String(n).padStart(2, '0')
const ymd = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
const PAGE_SIZE = 15

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

const hours = (minutes: number) => (minutes / 60).toFixed(1)

/** datetime-local 的 "yyyy-MM-ddTHH:mm" → 后端 "yyyy-MM-dd HH:mm:ss" */
function toPunchTime(v: string): string {
  if (!v) return ''
  const s = v.replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : `${s}:00`
}

const myEmpId = computed(() => appStore.employee.id)
const employees = computed(() => adminStore.employees)

const storeId = computed(() => {
  const own = employees.value.find((e) => e.id === myEmpId.value)?.storeId
  if (own) return own
  const counter = new Map<string, number>()
  for (const e of employees.value) if (e.storeId) counter.set(e.storeId, (counter.get(e.storeId) ?? 0) + 1)
  return Array.from(counter.entries()).sort((a, b) => b[1] - a[1])[0]?.[0] ?? ''
})

const empOptions = computed(() =>
  employees.value.filter((e) => e.status === 1).map((e) => ({ id: e.id, name: e.empName })),
)

function monthStart() {
  const d = new Date()
  return ymd(new Date(d.getFullYear(), d.getMonth(), 1))
}

const startDate = ref(monthStart())
const endDate = ref(ymd(new Date()))
const empFilter = ref('')
const absentOnly = ref(false)
const page = ref(1)
const data = ref<ApiPage<AttendanceVO>>({ records: [], total: 0, size: PAGE_SIZE, current: 1, pages: 0 })
const summary = ref<AttendanceSummaryVO | null>(null)
const loading = ref(true)
const error = ref('')
const importOpen = ref(false)
const fixing = ref<AttendanceVO | null>(null)
const patchOpen = ref(false)

async function load() {
  loading.value = true
  try {
    const [pageData, sum] = await Promise.all([
      attendancePage({
        storeId: storeId.value || undefined,
        employeeId: empFilter.value || undefined,
        startDate: startDate.value,
        endDate: endDate.value,
        absentFlag: absentOnly.value ? 1 : undefined,
        current: page.value,
        size: PAGE_SIZE,
      }),
      attendanceSummary({
        storeId: storeId.value || undefined,
        employeeId: empFilter.value || undefined,
        startDate: startDate.value,
        endDate: endDate.value,
      }),
    ])
    data.value = pageData
    summary.value = sum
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
watch([storeId, empFilter, startDate, endDate, absentOnly, page], () => void load(), { immediate: true })

const total = computed(() => Number(data.value.total) || 0)
const pages = computed(() => Math.max(1, Number(data.value.pages) || 1))

/* ------------------------------ 导入打卡 ------------------------------ */
const importText = ref('')
const importResult = ref<AttendanceImportResult | null>(null)
const importSaving = ref(false)

function openImport() {
  importText.value = ''
  importResult.value = null
  importSaving.value = false
  importOpen.value = true
}

async function submitImport() {
  let items: AttendanceImportItem[]
  try {
    const parsed = JSON.parse(importText.value) as AttendanceImportItem[]
    if (!Array.isArray(parsed) || !parsed.length) throw new Error('请粘贴非空的 JSON 数组')
    for (const it of parsed) {
      if (!it || !it.employeeNo || !it.punchTime) throw new Error('每条记录都需要 employeeNo 与 punchTime')
    }
    items = parsed
  } catch (e) {
    appStore.showToast(e instanceof Error ? e.message : 'JSON 格式不正确', true)
    return
  }
  importSaving.value = true
  try {
    const r = await importAttendance(items)
    importResult.value = r
    appStore.showToast(`导入完成：接收 ${r.accepted} 条，跳过 ${r.skipped} 条`, r.failures.length > 0)
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    importSaving.value = false
  }
}

/* ------------------------------ 修正考勤 ------------------------------ */
const fixForm = reactive({
  shouldMinutes: '',
  actualMinutes: '',
  lateMinutes: '',
  earlyMinutes: '',
  overtimeMinutes: '',
  absentFlag: 0 as 0 | 1,
  remark: '',
})
const fixSaving = ref(false)

function openFix(record: AttendanceVO) {
  Object.assign(fixForm, {
    shouldMinutes: String(record.shouldMinutes),
    actualMinutes: String(record.actualMinutes),
    lateMinutes: String(record.lateMinutes),
    earlyMinutes: String(record.earlyMinutes),
    overtimeMinutes: String(record.overtimeMinutes),
    absentFlag: record.absentFlag,
    remark: '',
  })
  fixing.value = record
}

async function submitFix() {
  if (!fixing.value) return
  const record = fixing.value
  fixSaving.value = true
  try {
    await fixAttendance(record.id, {
      shouldMinutes: Number(fixForm.shouldMinutes) || 0,
      actualMinutes: Number(fixForm.actualMinutes) || 0,
      lateMinutes: Number(fixForm.lateMinutes) || 0,
      earlyMinutes: Number(fixForm.earlyMinutes) || 0,
      overtimeMinutes: Number(fixForm.overtimeMinutes) || 0,
      absentFlag: fixForm.absentFlag,
      remark: fixForm.remark.trim() || undefined,
    })
    appStore.showToast(`已修正 ${record.empName ?? record.empNo ?? record.employeeId} 的考勤`)
    fixing.value = null
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    fixSaving.value = false
  }
}

/* ------------------------------ 补卡 ------------------------------ */
const patchForm = reactive({ employeeId: '', workDate: ymd(new Date()), punchTime: '', reason: '' })
const patchSaving = ref(false)

function openPatch() {
  Object.assign(patchForm, { employeeId: '', workDate: ymd(new Date()), punchTime: '', reason: '' })
  patchSaving.value = false
  patchOpen.value = true
}

async function submitPatch() {
  if (!patchForm.employeeId) {
    appStore.showToast('请选择员工', true)
    return
  }
  if (!patchForm.workDate || !patchForm.punchTime) {
    appStore.showToast('请填写日期与打卡时间', true)
    return
  }
  patchSaving.value = true
  try {
    await patchAttendance({
      employeeId: patchForm.employeeId,
      workDate: patchForm.workDate,
      punchTime: toPunchTime(patchForm.punchTime),
      reason: patchForm.reason.trim() || undefined,
    })
    appStore.showToast('补卡已提交')
    patchOpen.value = false
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    patchSaving.value = false
  }
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">HR · ATTENDANCE</p>
        <h1 class="page-title">考勤。</h1>
        <p class="page-desc">
          按日汇总应出勤与实际出勤：迟到、早退、旷工、加班逐项核算，支持导入原始打卡与人工修正。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          区间 <b>{{ startDate }}</b> 至 {{ endDate }}
        </div>
        <template v-if="appStore.can('hr:attendance')">
          <button class="btn btn-ghost" @click="openPatch()">
            <Icon name="i-clock" />
            补卡
          </button>
          <button class="btn btn-primary" @click="openImport()">
            <Icon name="i-plus" />
            导入打卡
          </button>
        </template>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>出勤率</span>
        <b>{{ summary ? (summary.attendanceRate * 100).toFixed(1) : '—' }}<small>%</small></b>
      </div>
      <div class="member-stat">
        <span>总工时</span>
        <b>{{ summary ? hours(summary.totalMinutes) : '—' }}<small>小时</small></b>
      </div>
      <div class="member-stat">
        <span>加班</span>
        <b>{{ summary ? hours(summary.overtimeMinutes) : '—' }}<small>小时</small></b>
      </div>
      <div class="member-stat">
        <span>迟到 / 旷工</span>
        <b>{{ summary ? `${summary.lateCount} / ${summary.absentCount}` : '—' }}<small>次</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          :class="'filter-chip ' + (absentOnly ? '' : 'active')"
          @click="absentOnly = false; page = 1"
        >
          全部记录
        </button>
        <button
          :class="'filter-chip ' + (absentOnly ? 'active' : '')"
          @click="absentOnly = true; page = 1"
        >
          仅旷工
        </button>
      </div>
      <div class="filter-tools">
        <input v-model="startDate" class="field" type="date" :style="{ width: '140px', height: '34px' }" @change="page = 1" />
        <span :style="{ fontSize: '10px', color: 'var(--muted)' }">至</span>
        <input v-model="endDate" class="field" type="date" :style="{ width: '140px', height: '34px' }" @change="page = 1" />
        <select v-model="empFilter" class="field" :style="{ width: '150px', height: '34px' }" @change="page = 1">
          <option value="">全部员工</option>
          <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
        </select>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" :style="{ minWidth: '1060px' }">
        <thead>
          <tr>
            <th>员工</th>
            <th>日期</th>
            <th>应出勤</th>
            <th>实际</th>
            <th>迟到 / 早退</th>
            <th>加班</th>
            <th>状态</th>
            <th>来源</th>
            <th :style="{ textAlign: 'right' }">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="9"><div class="table-empty">正在加载考勤…</div></td>
          </tr>
          <tr v-else-if="error">
            <td colspan="9"><div class="table-empty">{{ error }}</div></td>
          </tr>
          <template v-else-if="data.records.length">
            <tr v-for="a in data.records" :key="a.id">
              <td>
                <b>{{ a.empName ?? a.employeeId }}</b>
                <span class="sub">{{ a.empNo ?? '' }}</span>
              </td>
              <td><span class="num">{{ a.workDate ?? '—' }}</span></td>
              <td>
                <span class="num">{{ a.shouldMinutes }}</span>
                <span class="sub">分钟</span>
              </td>
              <td>
                <span class="num">{{ a.actualMinutes }}</span>
                <span class="sub">分钟</span>
              </td>
              <td>
                <span class="num">{{ a.lateMinutes }}</span>
                <span class="sub">/ {{ a.earlyMinutes }} 分钟</span>
              </td>
              <td>
                <span class="num">{{ a.overtimeMinutes }}</span>
                <span class="sub">分钟</span>
              </td>
              <td>
                <div class="tag-row">
                  <span v-if="a.absentFlag === 1" class="tag tag-red">旷工</span>
                  <span v-if="a.lateMinutes > 0" class="tag tag-amber">迟到</span>
                  <span v-if="a.earlyMinutes > 0" class="tag tag-orange">早退</span>
                  <span v-if="a.lockedFlag === 1" class="tag tag-soft">已锁定</span>
                  <span
                    v-if="a.absentFlag === 0 && a.lateMinutes === 0 && a.earlyMinutes === 0 && a.lockedFlag === 0"
                    class="tag tag-green"
                  >正常</span>
                </div>
              </td>
              <td><span class="num">{{ a.source }}</span></td>
              <td>
                <div class="row-actions">
                  <button v-if="appStore.can('hr:attendance') && a.lockedFlag === 0" class="action-link" @click="openFix(a)">修正</button>
                  <span v-else class="status-text muted">—</span>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="9"><div class="table-empty">该区间没有考勤记录</div></td>
          </tr>
        </tbody>
      </table>
      <div class="pager">
        <span>共 <b :style="{ color: 'var(--ink-soft)' }">{{ total }}</b> 条 · 第 {{ page }}/{{ pages }} 页</span>
        <div class="pager-btns">
          <button :disabled="page <= 1" @click="page = page - 1">上一页</button>
          <button class="on">{{ page }}</button>
          <button :disabled="page >= pages" @click="page = page + 1">下一页</button>
        </div>
      </div>
    </div>

    <ModalShell v-if="importOpen" :on-close="() => (importOpen = false)" width="min(720px,100%)">
      <ModalHead
        kicker="ATTENDANCE · IMPORT"
        title="导入打卡记录"
        sub="粘贴考勤机导出的 JSON 数组；punchTime 使用 yyyy-MM-dd HH:mm:ss。"
        :on-close="() => (importOpen = false)"
      />
      <div class="modal-body">
        <div class="form-block">
          <label class="field-label">打卡数据（JSON 数组）</label>
          <textarea
            v-model="importText"
            class="field"
            :style="{ height: '140px', paddingTop: '8px' }"
            placeholder='[{"employeeNo":"1001","punchTime":"2026-11-26 08:58:00","deviceId":"D01"}]'
          />
          <p v-if="importResult" :style="{ fontSize: '11px', color: 'var(--muted)' }">
            接收 <b :style="{ color: 'var(--forest)' }">{{ importResult.accepted }}</b> 条 · 跳过
            <b>{{ importResult.skipped }}</b> 条 · 失败
            <b :style="{ color: importResult.failures.length ? 'var(--red)' : 'var(--muted)' }">{{ importResult.failures.length }}</b> 条
          </p>
          <div v-if="importResult && importResult.failures.length" class="table-wrap">
            <table class="data-table dense">
              <thead>
                <tr>
                  <th>工号</th>
                  <th>打卡时间</th>
                  <th>错误码</th>
                  <th>原因</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(f, i) in importResult.failures" :key="`${f.employeeNo}-${f.punchTime}-${i}`">
                  <td>{{ f.employeeNo ?? '—' }}</td>
                  <td>{{ f.punchTime ?? '—' }}</td>
                  <td><span class="num">{{ f.code }}</span></td>
                  <td>{{ f.message }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
      <ModalFoot note="重复或无法匹配的打卡会逐条返回失败">
        <button class="btn btn-ghost" :disabled="importSaving" @click="importOpen = false">关闭</button>
        <button class="btn btn-primary" :disabled="importSaving" @click="void submitImport()">
          {{ importSaving ? '导入中…' : '开始导入' }}
        </button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="fixing" :on-close="() => (fixing = null)" width="min(640px,100%)">
      <ModalHead
        kicker="ATTENDANCE · FIX"
        :title="`修正考勤 · ${fixing.empName ?? fixing.employeeId}`"
        :sub="`${fixing.workDate ?? ''} · 已锁定记录不可修正（HR_006）`"
        :on-close="() => (fixing = null)"
      />
      <div class="modal-body">
        <div class="form-block">
          <div class="form-cols">
            <div>
              <label class="field-label">应出勤（分钟）</label>
              <input v-model="fixForm.shouldMinutes" class="field" type="number" />
            </div>
            <div>
              <label class="field-label">实际（分钟）</label>
              <input v-model="fixForm.actualMinutes" class="field" type="number" />
            </div>
            <div>
              <label class="field-label">迟到（分钟）</label>
              <input v-model="fixForm.lateMinutes" class="field" type="number" />
            </div>
            <div>
              <label class="field-label">早退（分钟）</label>
              <input v-model="fixForm.earlyMinutes" class="field" type="number" />
            </div>
            <div>
              <label class="field-label">加班（分钟）</label>
              <input v-model="fixForm.overtimeMinutes" class="field" type="number" />
            </div>
            <div>
              <label class="field-label">是否旷工</label>
              <select v-model.number="fixForm.absentFlag" class="field">
                <option :value="0">否</option>
                <option :value="1">是</option>
              </select>
            </div>
          </div>
          <div>
            <label class="field-label">修正原因</label>
            <input v-model="fixForm.remark" class="field" placeholder="如：设备漏打卡，核实后排班补正" />
          </div>
        </div>
      </div>
      <ModalFoot note="修正会写入审计日志">
        <button class="btn btn-ghost" :disabled="fixSaving" @click="fixing = null">取消</button>
        <button class="btn btn-primary" :disabled="fixSaving" @click="void submitFix()">
          {{ fixSaving ? '保存中…' : '保存修正' }}
        </button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="patchOpen" :on-close="() => (patchOpen = false)" width="min(620px,100%)">
      <ModalHead
        kicker="ATTENDANCE · PATCH"
        title="补卡"
        sub="为漏打卡的员工补一条打卡记录，按班次重新核算当日考勤。"
        :on-close="() => (patchOpen = false)"
      />
      <div class="modal-body">
        <div class="form-block">
          <div class="form-cols">
            <div>
              <label class="field-label">员工 *</label>
              <select v-model="patchForm.employeeId" class="field">
                <option value="">请选择员工</option>
                <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
              </select>
            </div>
            <div>
              <label class="field-label">工作日期 *</label>
              <input v-model="patchForm.workDate" class="field" type="date" />
            </div>
            <div>
              <label class="field-label">打卡时间 *</label>
              <input v-model="patchForm.punchTime" class="field" type="datetime-local" />
            </div>
          </div>
          <div>
            <label class="field-label">补卡原因</label>
            <input v-model="patchForm.reason" class="field" placeholder="如：外出调货返店漏打卡" />
          </div>
        </div>
      </div>
      <ModalFoot note="补卡按 HR_007 / HR_008 校验">
        <button class="btn btn-ghost" :disabled="patchSaving" @click="patchOpen = false">取消</button>
        <button class="btn btn-primary" :disabled="patchSaving" @click="void submitPatch()">
          {{ patchSaving ? '提交中…' : '提交补卡' }}
        </button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>