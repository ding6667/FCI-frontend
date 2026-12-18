<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { cancelLeave, leaveBalance, leavePage, submitLeave } from '@/api/hr'
import type { ApiPage, LeaveBalanceVO, LeaveStatus, LeaveType, LeaveVO } from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const appStore = useAppStore()
const adminStore = useAdminStore()

const PAGE_SIZE = 10

const LEAVE_TYPE_LABEL: Record<LeaveType, string> = {
  ANNUAL: '年假',
  SICK: '病假',
  PERSONAL: '事假',
  MARRIAGE: '婚假',
  FUNERAL: '丧假',
  MATERNITY: '产假',
  COMPENSATORY: '调休',
}

const LEAVE_STATUS: { value: LeaveStatus; label: string; tag: string }[] = [
  { value: 0, label: '待审', tag: 'tag-amber' },
  { value: 1, label: '通过', tag: 'tag-green' },
  { value: 2, label: '驳回', tag: 'tag-red' },
  { value: 3, label: '撤销', tag: 'tag-soft' },
]

function statusOf(status: LeaveStatus) {
  return LEAVE_STATUS.find((s) => s.value === status)
}

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

/** datetime-local 的 "yyyy-MM-ddTHH:mm" → 后端 "yyyy-MM-dd HH:mm:ss" */
function toDbTime(v: string): string {
  if (!v) return ''
  const s = v.replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : `${s}:00`
}

const employees = computed(() => adminStore.employees)
const empOptions = computed(() =>
  employees.value.filter((e) => e.status === 1).map((e) => ({ id: e.id, name: e.empName })),
)

type SegKey = '全部' | '待审' | '通过' | '驳回' | '撤销'

const SEGS: { key: SegKey; value: LeaveStatus | null }[] = [
  { key: '全部', value: null },
  { key: '待审', value: 0 },
  { key: '通过', value: 1 },
  { key: '驳回', value: 2 },
  { key: '撤销', value: 3 },
]

const seg = ref<SegKey>('全部')
const empFilter = ref('')
const page = ref(1)
const data = ref<ApiPage<LeaveVO>>({ records: [], total: 0, size: PAGE_SIZE, current: 1, pages: 0 })
const loading = ref(true)
const error = ref('')
const submitOpen = ref(false)
const canceling = ref<LeaveVO | null>(null)
const busy = ref(false)

const balEmp = ref('')
const balYear = ref(String(new Date().getFullYear()))
const balances = ref<LeaveBalanceVO[]>([])

async function load() {
  loading.value = true
  try {
    const res = await leavePage({
      employeeId: empFilter.value || undefined,
      status: SEGS.find((s) => s.key === seg.value)?.value ?? undefined,
      current: page.value,
      size: PAGE_SIZE,
    })
    data.value = res
    error.value = ''
  } catch (e) {
    error.value = errText(e)
  } finally {
    loading.value = false
  }
}

async function loadBalance() {
  try {
    balances.value = await leaveBalance(balEmp.value || undefined, Number(balYear.value) || undefined)
  } catch (e) {
    appStore.showToast(errText(e), true)
  }
}

onMounted(() => {
  void adminStore.refresh()
})
watch([empFilter, seg, page], () => void load(), { immediate: true })
watch([balEmp, balYear], () => void loadBalance(), { immediate: true })

const total = computed(() => Number(data.value.total) || 0)
const pages = computed(() => Math.max(1, Number(data.value.pages) || 1))
const pending = computed(() => data.value.records.filter((l) => l.status === 0).length)
const passed = computed(() => data.value.records.filter((l) => l.status === 1).length)
const rejected = computed(() => data.value.records.filter((l) => l.status === 2).length)
const totalHours = computed(() => data.value.records.reduce((sum, l) => sum + l.durationHours, 0))

async function doCancel() {
  if (!canceling.value) return
  busy.value = true
  try {
    await cancelLeave(canceling.value.id)
    appStore.showToast('请假已撤销')
    canceling.value = null
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    busy.value = false
  }
}

/* ------------------------------ 提交请假 ------------------------------ */
const submitForm = reactive({
  employeeId: '',
  leaveType: 'ANNUAL' as LeaveType,
  startTime: '',
  endTime: '',
  reason: '',
  attachment: '',
})
const submitSaving = ref(false)

function openSubmit() {
  Object.assign(submitForm, { employeeId: '', leaveType: 'ANNUAL' as LeaveType, startTime: '', endTime: '', reason: '', attachment: '' })
  submitSaving.value = false
  submitOpen.value = true
}

async function submitLeaveForm() {
  if (!submitForm.startTime || !submitForm.endTime) {
    appStore.showToast('请填写请假开始与结束时间', true)
    return
  }
  if (toDbTime(submitForm.startTime) > toDbTime(submitForm.endTime)) {
    appStore.showToast('开始时间不能晚于结束时间', true)
    return
  }
  submitSaving.value = true
  try {
    const r = await submitLeave({
      employeeId: submitForm.employeeId || undefined,
      leaveType: submitForm.leaveType,
      startTime: toDbTime(submitForm.startTime),
      endTime: toDbTime(submitForm.endTime),
      reason: submitForm.reason.trim() || undefined,
      attachment: submitForm.attachment.trim() || undefined,
    })
    appStore.showToast(`请假已提交，审批单号 ${r.approvalNo}`)
    submitOpen.value = false
    await load()
    await loadBalance()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    submitSaving.value = false
  }
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">HR · LEAVE</p>
        <h1 class="page-title">请假。</h1>
        <p class="page-desc">
          请假走审批：待审期间可撤销，审批通过后写入排班与考勤。余额按假种与年度核算。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          本页待审 <b>{{ pending }}</b> 笔
        </div>
        <button v-if="appStore.can('hr:leave')" class="btn btn-primary" @click="openSubmit()">
          <Icon name="i-plus" />
          提交请假
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>待审</span>
        <b>{{ pending }}<small>笔</small></b>
      </div>
      <div class="member-stat">
        <span>已通过</span>
        <b>{{ passed }}<small>笔</small></b>
      </div>
      <div class="member-stat">
        <span>已驳回</span>
        <b>{{ rejected }}<small>笔</small></b>
      </div>
      <div class="member-stat">
        <span>本页请假时长</span>
        <b>{{ totalHours.toFixed(1) }}<small>小时</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="seg">
        <button
          v-for="s in SEGS"
          :key="s.key"
          :class="seg === s.key ? 'on' : ''"
          @click="seg = s.key; page = 1"
        >
          {{ s.key }}
        </button>
      </div>
      <div class="filter-tools">
        <select v-model="empFilter" class="field" :style="{ width: '150px', height: '34px' }" @change="page = 1">
          <option value="">全部员工</option>
          <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
        </select>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" :style="{ minWidth: '1080px' }">
        <thead>
          <tr>
            <th>员工</th>
            <th>假种</th>
            <th>起止</th>
            <th>时长</th>
            <th>事由</th>
            <th>审批单号</th>
            <th>状态</th>
            <th>提交时间</th>
            <th :style="{ textAlign: 'right' }">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="9"><div class="table-empty">正在加载请假记录…</div></td>
          </tr>
          <tr v-else-if="error">
            <td colspan="9"><div class="table-empty">{{ error }}</div></td>
          </tr>
          <template v-else-if="data.records.length">
            <tr v-for="l in data.records" :key="l.id">
              <td><b>{{ l.empName ?? l.employeeId }}</b></td>
              <td>{{ LEAVE_TYPE_LABEL[l.leaveType] }}</td>
              <td>
                <span class="num">{{ l.startTime ?? '—' }}</span>
                <span class="sub">{{ l.endTime ?? '—' }}</span>
              </td>
              <td>
                <span class="num">{{ l.durationHours.toFixed(1) }}</span>
                <span class="sub">小时</span>
              </td>
              <td :style="{ maxWidth: '220px' }">
                <span :style="{ fontSize: '10px', color: 'var(--muted)' }">{{ l.reason ?? '—' }}</span>
              </td>
              <td><span class="num">{{ l.approvalNo ?? '—' }}</span></td>
              <td>
                <span :class="'tag ' + (statusOf(l.status)?.tag ?? 'tag-soft')">{{ statusOf(l.status)?.label ?? l.status }}</span>
              </td>
              <td><span class="num" :style="{ fontSize: '9.5px' }">{{ l.createTime ?? '—' }}</span></td>
              <td>
                <div class="row-actions">
                  <button
                    v-if="appStore.can('hr:leave') && (l.status === 0 || l.status === 1)"
                    class="action-link red"
                    @click="canceling = l"
                  >撤销</button>
                  <span v-else class="status-text muted">—</span>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="9"><div class="table-empty">没有匹配的请假记录</div></td>
          </tr>
        </tbody>
      </table>
      <div class="pager">
        <span>共 <b :style="{ color: 'var(--ink-soft)' }">{{ total }}</b> 笔 · 第 {{ page }}/{{ pages }} 页</span>
        <div class="pager-btns">
          <button :disabled="page <= 1" @click="page = page - 1">上一页</button>
          <button class="on">{{ page }}</button>
          <button :disabled="page >= pages" @click="page = page + 1">下一页</button>
        </div>
      </div>
    </div>

    <div class="table-wrap" :style="{ marginTop: '12px' }">
      <div class="filter-row" :style="{ borderTop: 0 }">
        <div class="filter-chips">
          <span :style="{ fontSize: '11px', color: 'var(--ink-soft)', fontWeight: 600 }">请假余额</span>
        </div>
        <div class="filter-tools">
          <select v-model="balEmp" class="field" :style="{ width: '150px', height: '34px' }">
            <option value="">本人</option>
            <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
          </select>
          <input v-model="balYear" class="field" :style="{ width: '90px', height: '34px' }" type="number" />
          <button class="btn btn-ghost" @click="void loadBalance()">
            <Icon name="i-refresh" />
            查询
          </button>
        </div>
      </div>
      <table class="data-table dense">
        <thead>
          <tr>
            <th>假种</th>
            <th>年度</th>
            <th>总额度</th>
            <th>已用</th>
            <th>剩余</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="balances.length">
            <tr v-for="b in balances" :key="b.id">
              <td>{{ LEAVE_TYPE_LABEL[b.leaveType] }}</td>
              <td><span class="num">{{ b.year }}</span></td>
              <td>
                <span class="num">{{ b.totalHours }}</span>
                <span class="sub">小时</span>
              </td>
              <td>
                <span class="num">{{ b.usedHours }}</span>
                <span class="sub">小时</span>
              </td>
              <td>
                <span class="num" :style="b.availableHours <= 0 ? { color: 'var(--red)' } : undefined">{{ b.availableHours }}</span>
                <span class="sub">小时</span>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="5"><div class="table-empty">该员工本年度没有请假余额记录</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>余额不足提交请假会返回 HR_005</span>
        <span>撤销仅对待审与已通过记录可用</span>
      </div>
    </div>

    <ModalShell v-if="submitOpen" :on-close="() => (submitOpen = false)" width="min(680px,100%)">
      <ModalHead
        kicker="LEAVE · SUBMIT"
        title="提交请假"
        sub="不选员工即为本人提交；提交后进入审批中心，审批通过才计入排班与考勤。"
        :on-close="() => (submitOpen = false)"
      />
      <div class="modal-body">
        <div class="form-block">
          <div class="form-cols">
            <div>
              <label class="field-label">员工</label>
              <select v-model="submitForm.employeeId" class="field">
                <option value="">本人</option>
                <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
              </select>
            </div>
            <div>
              <label class="field-label">假种 *</label>
              <select v-model="submitForm.leaveType" class="field">
                <option v-for="(label, k) in LEAVE_TYPE_LABEL" :key="k" :value="k">{{ label }}</option>
              </select>
            </div>
            <div>
              <label class="field-label">开始时间 *</label>
              <input v-model="submitForm.startTime" class="field" type="datetime-local" />
            </div>
            <div>
              <label class="field-label">结束时间 *</label>
              <input v-model="submitForm.endTime" class="field" type="datetime-local" />
            </div>
          </div>
          <div>
            <label class="field-label">事由</label>
            <input v-model="submitForm.reason" class="field" placeholder="如：家中老人住院陪护" />
          </div>
          <div>
            <label class="field-label">附件（凭证 URL / 编号）</label>
            <input v-model="submitForm.attachment" class="field" placeholder="诊断证明 / 结婚证扫描件" />
          </div>
        </div>
      </div>
      <ModalFoot note="余额不足返回 HR_005，类型与时段冲突返回 HR_004">
        <button class="btn btn-ghost" :disabled="submitSaving" @click="submitOpen = false">取消</button>
        <button class="btn btn-primary" :disabled="submitSaving" @click="void submitLeaveForm()">
          {{ submitSaving ? '提交中…' : '提交请假' }}
        </button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="canceling" :on-close="() => (canceling = null)" width="min(520px,100%)">
      <ModalHead
        kicker="LEAVE · CANCEL"
        :title="`撤销请假 · ${canceling.empName ?? canceling.employeeId}`"
        :sub="`${LEAVE_TYPE_LABEL[canceling.leaveType]} ${canceling.startTime ?? ''} 起，共 ${canceling.durationHours} 小时。`"
        :on-close="() => (canceling = null)"
      />
      <div class="modal-body">
        <p :style="{ fontSize: '11px', color: 'var(--muted)' }">
          撤销后审批单同步关闭；已通过且已排入考勤的时段需要考勤修正。
        </p>
      </div>
      <ModalFoot note="状态不允许撤销时返回 HR_004">
        <button class="btn btn-ghost" :disabled="busy" @click="canceling = null">取消</button>
        <button class="btn btn-danger" :disabled="busy" @click="void doCancel()">
          {{ busy ? '撤销中…' : '确认撤销' }}
        </button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>