<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { createShift, deleteShift, listShifts, updateShift } from '@/api/hr'
import type { ShiftSaveCmd, ShiftVO } from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const appStore = useAppStore()
const adminStore = useAdminStore()

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

interface ShiftFormState {
  shiftCode: string
  shiftName: string
  startTime: string
  endTime: string
  breakMinutes: string
  crossDay: 0 | 1
  remark: string
}

function formOf(shift?: ShiftVO): ShiftFormState {
  if (!shift) {
    return { shiftCode: '', shiftName: '', startTime: '09:00', endTime: '18:00', breakMinutes: '60', crossDay: 0, remark: '' }
  }
  return {
    shiftCode: shift.shiftCode,
    shiftName: shift.shiftName,
    startTime: shift.startTime,
    endTime: shift.endTime,
    breakMinutes: String(shift.breakMinutes),
    crossDay: shift.crossDay,
    remark: shift.remark ?? '',
  }
}

type StatusKey = '全部' | '启用' | '停用'

const STATUS_FILTERS: { key: StatusKey; value: number | null }[] = [
  { key: '全部', value: null },
  { key: '启用', value: 1 },
  { key: '停用', value: 0 },
]

const myEmpId = computed(() => appStore.employee.id)
const employees = computed(() => adminStore.employees)

const storeId = computed(() => {
  const own = employees.value.find((e) => e.id === myEmpId.value)?.storeId
  if (own) return own
  const counter = new Map<string, number>()
  for (const e of employees.value) if (e.storeId) counter.set(e.storeId, (counter.get(e.storeId) ?? 0) + 1)
  return Array.from(counter.entries()).sort((a, b) => b[1] - a[1])[0]?.[0] ?? ''
})

const list = ref<ShiftVO[]>([])
const loading = ref(true)
const error = ref('')
const status = ref<StatusKey>('全部')
const keyword = ref('')
const removing = ref<ShiftVO | null>(null)
const deleting = ref(false)

const formOpen = ref<{ shift?: ShiftVO } | null>(null)
const form = ref<ShiftFormState>(formOf())
const formErr = ref<Record<string, string>>({})
const formSaving = ref(false)

async function load() {
  loading.value = true
  try {
    list.value = await listShifts(storeId.value || undefined)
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
watch(storeId, () => void load(), { immediate: true })

const active = computed(() => STATUS_FILTERS.find((f) => f.key === status.value)?.value ?? null)
const kw = computed(() => keyword.value.trim().toLowerCase())
const rows = computed(() =>
  list.value.filter((s) => {
    const statusOK = active.value === null || s.status === active.value
    const kwOK = !kw.value || s.shiftName.toLowerCase().includes(kw.value) || s.shiftCode.toLowerCase().includes(kw.value)
    return statusOK && kwOK
  }),
)

const enabled = computed(() => list.value.filter((s) => s.status === 1).length)
const crossDay = computed(() => list.value.filter((s) => s.crossDay === 1).length)

function openForm(shift?: ShiftVO) {
  form.value = formOf(shift)
  formErr.value = {}
  formOpen.value = { shift }
}

function closeForm() {
  formOpen.value = null
}

function setField<K extends keyof ShiftFormState>(k: K, v: ShiftFormState[K]) {
  form.value = { ...form.value, [k]: v } as ShiftFormState
  formErr.value = { ...formErr.value, [k]: '' }
}

async function submitForm() {
  const shift = formOpen.value?.shift
  const f = form.value
  const next: Record<string, string> = {}
  if (!f.shiftCode.trim()) next.shiftCode = '请填写班次编码'
  if (!f.shiftName.trim()) next.shiftName = '请填写班次名称'
  if (!f.startTime) next.startTime = '请选择上班时间'
  if (!f.endTime) next.endTime = '请选择下班时间'
  if (!storeId.value) next.form = '未识别当前门店，请刷新页面后重试'
  if (Object.keys(next).length) {
    formErr.value = next
    return
  }
  formSaving.value = true
  try {
    const cmd: ShiftSaveCmd = {
      storeId: storeId.value,
      shiftCode: f.shiftCode.trim(),
      shiftName: f.shiftName.trim(),
      startTime: f.startTime,
      endTime: f.endTime,
      breakMinutes: Number(f.breakMinutes) || 0,
      crossDay: f.crossDay,
      remark: f.remark.trim() || undefined,
    }
    if (shift) await updateShift(shift.id, cmd)
    else await createShift(cmd)
    appStore.showToast(shift ? `已更新班次「${cmd.shiftName}」` : `已新增班次「${cmd.shiftName}」`)
    formOpen.value = null
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    formSaving.value = false
  }
}

async function doDelete() {
  if (!removing.value) return
  deleting.value = true
  try {
    await deleteShift(removing.value.id)
    appStore.showToast(`已删除班次「${removing.value.shiftName}」`)
    removing.value = null
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">HR · SHIFT</p>
        <h1 class="page-title">班次。</h1>
        <p class="page-desc">
          班次定义了上班区间与休息时长，排班按班次落位，考勤按班次核算应出勤。停用前请确认不再新排。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          启用 <b>{{ enabled }}</b> / {{ list.length }} 个班次
        </div>
        <button v-if="appStore.can('hr:shift')" class="btn btn-primary" @click="openForm()">
          <Icon name="i-plus" />
          新增班次
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>班次总数</span>
        <b>{{ list.length }}<small>个</small></b>
      </div>
      <div class="member-stat">
        <span>启用中</span>
        <b>{{ enabled }}<small>个</small></b>
      </div>
      <div class="member-stat">
        <span>已停用</span>
        <b>{{ list.length - enabled }}<small>个</small></b>
      </div>
      <div class="member-stat">
        <span>跨天班次</span>
        <b>{{ crossDay }}<small>个</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          v-for="f in STATUS_FILTERS"
          :key="f.key"
          :class="'filter-chip ' + (status === f.key ? 'active' : '')"
          @click="status = f.key"
        >
          {{ f.key }}
          <span>{{ f.value === null ? list.length : list.filter((s) => s.status === f.value).length }}</span>
        </button>
      </div>
      <div class="filter-tools">
        <div class="search-field" :style="{ width: '240px' }">
          <Icon name="i-search" />
          <input v-model="keyword" class="field" :style="{ height: '34px' }" placeholder="搜索班次名称 / 编码" />
        </div>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" :style="{ minWidth: '940px' }">
        <thead>
          <tr>
            <th>班次</th>
            <th>时间区间</th>
            <th>休息</th>
            <th>状态</th>
            <th>备注</th>
            <th :style="{ textAlign: 'right' }">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="6"><div class="table-empty">正在加载班次…</div></td>
          </tr>
          <tr v-else-if="error">
            <td colspan="6"><div class="table-empty">{{ error }}</div></td>
          </tr>
          <template v-else-if="rows.length">
            <tr v-for="s in rows" :key="s.id">
              <td>
                <b>{{ s.shiftName }}</b>
                <span class="sub">{{ s.shiftCode }}</span>
              </td>
              <td>
                <span class="num">{{ s.startTime }} — {{ s.endTime }}</span>
                <span v-if="s.crossDay === 1" class="tag tag-amber" :style="{ marginLeft: '6px' }">跨天</span>
              </td>
              <td>
                <span class="num">{{ s.breakMinutes }}</span>
                <span class="sub">分钟</span>
              </td>
              <td>
                <span :class="'tag ' + (s.status === 1 ? 'tag-green' : 'tag-soft')">{{ s.status === 1 ? '启用' : '停用' }}</span>
              </td>
              <td :style="{ maxWidth: '240px' }">
                <span :style="{ fontSize: '10px', color: 'var(--muted)' }">{{ s.remark ?? '—' }}</span>
              </td>
              <td>
                <div class="row-actions">
                  <button v-if="appStore.can('hr:shift')" class="action-link" @click="openForm(s)">编辑</button>
                  <button v-if="appStore.can('hr:shift')" class="action-link red" @click="removing = s">删除</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="6"><div class="table-empty">没有匹配的班次，换个筛选条件试试</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 {{ rows.length }} 个班次 · 变更全部写入审计日志</span>
        <span>删除已被排班引用的班次会返回 HR_009</span>
      </div>
    </div>

    <ModalShell v-if="formOpen" :on-close="closeForm" width="min(620px,100%)">
      <ModalHead
        :kicker="formOpen.shift ? 'SHIFT · UPDATE' : 'SHIFT · CREATE'"
        :title="formOpen.shift ? `编辑班次 · ${formOpen.shift.shiftName}` : '新增班次'"
        sub="班次是排班与考勤的基准；停用只影响后续排班，历史排班仍按原班次核算。"
        :on-close="closeForm"
      />
      <div class="modal-body">
        <div class="form-block">
          <div class="form-cols">
            <div>
              <label class="field-label">班次编码 *</label>
              <input :value="form.shiftCode" class="field" placeholder="A" @input="setField('shiftCode', ($event.target as HTMLInputElement).value)" />
              <span class="field-err">{{ formErr.shiftCode }}</span>
            </div>
            <div>
              <label class="field-label">班次名称 *</label>
              <input :value="form.shiftName" class="field" placeholder="早班" @input="setField('shiftName', ($event.target as HTMLInputElement).value)" />
              <span class="field-err">{{ formErr.shiftName }}</span>
            </div>
            <div>
              <label class="field-label">上班时间 *</label>
              <input :value="form.startTime" class="field" type="time" @input="setField('startTime', ($event.target as HTMLInputElement).value)" />
              <span class="field-err">{{ formErr.startTime }}</span>
            </div>
            <div>
              <label class="field-label">下班时间 *</label>
              <input :value="form.endTime" class="field" type="time" @input="setField('endTime', ($event.target as HTMLInputElement).value)" />
              <span class="field-err">{{ formErr.endTime }}</span>
            </div>
            <div>
              <label class="field-label">休息时长（分钟）</label>
              <input v-model="form.breakMinutes" class="field" type="number" :min="0" />
            </div>
            <div>
              <label class="field-label">是否跨天</label>
              <select v-model.number="form.crossDay" class="field">
                <option :value="0">当日结束</option>
                <option :value="1">跨天（如 22:00 — 次日 06:00）</option>
              </select>
            </div>
          </div>
          <div>
            <label class="field-label">备注</label>
            <input v-model="form.remark" class="field" placeholder="如：开店班 / 闭店班" />
          </div>
          <span class="field-err">{{ formErr.form }}</span>
        </div>
      </div>
      <ModalFoot note="保存后立即生效，可被排班引用">
        <button class="btn btn-ghost" :disabled="formSaving" @click="closeForm">取消</button>
        <button class="btn btn-primary" :disabled="formSaving" @click="void submitForm()">
          {{ formSaving ? '保存中…' : '保存班次' }}
        </button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="removing" :on-close="() => (removing = null)" width="min(520px,100%)">
      <ModalHead
        kicker="SHIFT · DELETE"
        :title="`删除班次 · ${removing.shiftName}`"
        sub="已被排班引用的班次不能删除，请先调整或停用。"
        :on-close="() => (removing = null)"
      />
      <div class="modal-body">
        <p :style="{ fontSize: '11px', color: 'var(--muted)' }">
          删除后该班次不再出现在排班候选里；历史排班记录保留。
        </p>
      </div>
      <ModalFoot note="引用中删除会返回 HR_009">
        <button class="btn btn-ghost" :disabled="deleting" @click="removing = null">取消</button>
        <button class="btn btn-danger" :disabled="deleting" @click="void doDelete()">
          {{ deleting ? '删除中…' : '确认删除' }}
        </button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>