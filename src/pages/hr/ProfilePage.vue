<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import { getEmployeeProfile, updateEmployeeProfile } from '@/api/hr'
import type { CertType, EmployeeProfileVO, EmployeeProfileSaveCmd } from '@/api/types'
import { STATUS_LABEL } from '@/data/adminMock'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const appStore = useAppStore()
const adminStore = useAdminStore()

const CERT_TYPE_LABEL: Record<CertType, string> = {
  HEALTH: '健康证',
  ONBOARD: '入职材料',
  TRAINING: '培训证书',
  OTHER: '其他',
}

const GENDER_LABEL: Record<number, string> = { 1: '男', 2: '女' }
const EMPLOYMENT_LABEL: Record<number, string> = { 1: '全职', 2: '兼职', 3: '小时工' }

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

interface ProfileFormState {
  birthDate: string
  gender: string
  emergencyContact: string
  emergencyPhone: string
  address: string
  employmentType: string
  probationEnd: string
  contractStart: string
  contractEnd: string
  leaveDate: string
}

function formOf(p: EmployeeProfileVO): ProfileFormState {
  return {
    birthDate: p.birthDate ?? '',
    gender: p.gender == null ? '' : String(p.gender),
    emergencyContact: p.emergencyContact ?? '',
    emergencyPhone: p.emergencyPhone ?? '',
    address: p.address ?? '',
    employmentType: p.employmentType == null ? '' : String(p.employmentType),
    probationEnd: p.probationEnd ?? '',
    contractStart: p.contractStart ?? '',
    contractEnd: p.contractEnd ?? '',
    leaveDate: p.leaveDate ?? '',
  }
}

const myEmpId = computed(() => appStore.employee.id)
const employees = computed(() => adminStore.employees)
const empOptions = computed(() => employees.value.map((e) => ({ id: e.id, name: `${e.empName}（${e.empNo}）` })))

const empId = ref('')
const profile = ref<EmployeeProfileVO | null>(null)
const form = ref<ProfileFormState | null>(null)
const loading = ref(false)
const error = ref('')
const saving = ref(false)

watch(
  [empId, myEmpId, employees],
  () => {
    if (empId.value) return
    if (myEmpId.value && employees.value.some((e) => e.id === myEmpId.value)) empId.value = myEmpId.value
    else if (employees.value.length) empId.value = employees.value[0].id
  },
  { immediate: true },
)

async function load() {
  if (!empId.value) return
  loading.value = true
  try {
    const vo = await getEmployeeProfile(empId.value)
    profile.value = vo
    form.value = formOf(vo)
    error.value = ''
  } catch (e) {
    profile.value = null
    form.value = null
    error.value = errText(e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void adminStore.refresh()
})
watch(empId, () => void load(), { immediate: true })

const editable = computed(() => appStore.can('employee:edit'))

function set<K extends keyof ProfileFormState>(k: K, v: ProfileFormState[K]) {
  form.value = form.value ? ({ ...form.value, [k]: v } as ProfileFormState) : form.value
}

function resetForm() {
  form.value = profile.value ? formOf(profile.value) : null
}

async function submit() {
  if (!profile.value || !form.value) return
  const f = form.value
  const cmd: EmployeeProfileSaveCmd = {
    birthDate: f.birthDate || undefined,
    gender: f.gender ? Number(f.gender) : undefined,
    emergencyContact: f.emergencyContact.trim() || undefined,
    emergencyPhone: f.emergencyPhone.trim() || undefined,
    address: f.address.trim() || undefined,
    employmentType: f.employmentType ? Number(f.employmentType) : undefined,
    probationEnd: f.probationEnd || undefined,
    contractStart: f.contractStart || undefined,
    contractEnd: f.contractEnd || undefined,
    leaveDate: f.leaveDate || undefined,
  }
  saving.value = true
  try {
    await updateEmployeeProfile(profile.value.id, cmd)
    appStore.showToast(`已更新 ${profile.value.empName} 的档案扩展信息`)
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">HR · PROFILE</p>
        <h1 class="page-title">人事档案。</h1>
        <p class="page-desc">
          在基础员工档案之上补充合同、紧急联系人与证照信息。身份证号脱敏只读，不可在此修改。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          当前员工 <b>{{ profile?.empName ?? '未选择' }}</b>
        </div>
        <select v-model="empId" class="field" :style="{ width: '220px', height: '34px' }">
          <option value="">选择员工</option>
          <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
        </select>
      </div>
    </div>

    <div v-if="loading" class="table-wrap">
      <div class="table-empty">正在加载人事档案…</div>
    </div>
    <div v-else-if="error" class="table-wrap">
      <div class="table-empty">{{ error }}</div>
    </div>
    <div v-else-if="!profile || !form" class="table-wrap">
      <div class="table-empty">请选择一名员工查看档案</div>
    </div>
    <template v-else>
      <div class="member-stats">
        <div class="member-stat">
          <span>工号</span>
          <b>{{ profile.empNo }}</b>
        </div>
        <div class="member-stat">
          <span>岗位</span>
          <b :style="{ fontSize: '15px' }">{{ profile.jobTitle ?? '—' }}</b>
        </div>
        <div class="member-stat">
          <span>在职状态</span>
          <b :style="{ fontSize: '15px' }">{{ STATUS_LABEL[profile.status] ?? profile.status }}</b>
        </div>
        <div class="member-stat">
          <span>证照</span>
          <b>{{ profile.certificates.length }}<small>条</small></b>
        </div>
      </div>

      <div class="table-wrap">
        <div class="table-foot" :style="{ borderTop: 0 }">
          <span>基本信息（只读）</span>
          <span>身份证号已脱敏</span>
        </div>
        <div class="modal-body" :style="{ padding: '4px 13px 12px' }">
          <div class="kv-grid">
            <div class="kv">
              <span>姓名</span>
              <b>{{ profile.empName }}</b>
            </div>
            <div class="kv">
              <span>门店</span>
              <b>{{ profile.storeName ?? '区域' }}</b>
            </div>
            <div class="kv">
              <span>入职日期</span>
              <b class="mono">{{ profile.entryDate ?? '—' }}</b>
            </div>
            <div class="kv">
              <span>身份证号（脱敏）</span>
              <b class="mono">{{ profile.idCard ?? '未登记' }}</b>
            </div>
            <div class="kv">
              <span>直属上级</span>
              <b>{{ profile.supervisorName ?? '—' }}</b>
            </div>
            <div class="kv">
              <span>离职日期</span>
              <b class="mono">{{ profile.leaveDate ?? '—' }}</b>
            </div>
          </div>
        </div>
      </div>

      <div class="table-wrap" :style="{ marginTop: '12px' }">
        <div class="table-foot" :style="{ borderTop: 0 }">
          <span>扩展信息</span>
          <span>{{ editable ? '修改后写入审计日志' : '无编辑权限，只读展示' }}</span>
        </div>
        <div class="modal-body" :style="{ padding: '4px 13px 12px' }">
          <div class="form-block">
            <div class="form-cols">
              <div>
                <label class="field-label">出生日期</label>
                <input v-model="form.birthDate" class="field" type="date" :disabled="!editable" />
              </div>
              <div>
                <label class="field-label">性别</label>
                <select v-model="form.gender" class="field" :disabled="!editable">
                  <option value="">未填</option>
                  <option value="1">{{ GENDER_LABEL[1] }}</option>
                  <option value="2">{{ GENDER_LABEL[2] }}</option>
                </select>
              </div>
              <div>
                <label class="field-label">用工类型</label>
                <select v-model="form.employmentType" class="field" :disabled="!editable">
                  <option value="">未填</option>
                  <option value="1">{{ EMPLOYMENT_LABEL[1] }}</option>
                  <option value="2">{{ EMPLOYMENT_LABEL[2] }}</option>
                  <option value="3">{{ EMPLOYMENT_LABEL[3] }}</option>
                </select>
              </div>
              <div>
                <label class="field-label">紧急联系人</label>
                <input v-model="form.emergencyContact" class="field" :disabled="!editable" placeholder="姓名 / 关系" />
              </div>
              <div>
                <label class="field-label">紧急联系电话</label>
                <input v-model="form.emergencyPhone" class="field" :disabled="!editable" placeholder="13800000000" />
              </div>
              <div>
                <label class="field-label">试用期结束</label>
                <input v-model="form.probationEnd" class="field" type="date" :disabled="!editable" />
              </div>
              <div>
                <label class="field-label">合同开始</label>
                <input v-model="form.contractStart" class="field" type="date" :disabled="!editable" />
              </div>
              <div>
                <label class="field-label">合同结束</label>
                <input v-model="form.contractEnd" class="field" type="date" :disabled="!editable" />
              </div>
              <div>
                <label class="field-label">离职日期</label>
                <input v-model="form.leaveDate" class="field" type="date" :disabled="!editable" />
              </div>
            </div>
            <div>
              <label class="field-label">住址</label>
              <input v-model="form.address" class="field" :disabled="!editable" placeholder="门店所在城市 · 详细地址" />
            </div>
          </div>
          <div v-if="editable" :style="{ display: 'flex', justifyContent: 'flex-end', gap: '8px', marginTop: '10px' }">
            <button class="btn btn-ghost" :disabled="saving" @click="resetForm()">
              <Icon name="i-refresh" />
              重置
            </button>
            <button class="btn btn-primary" :disabled="saving" @click="void submit()">
              {{ saving ? '保存中…' : '保存扩展信息' }}
            </button>
          </div>
        </div>
      </div>

      <div class="table-wrap" :style="{ marginTop: '12px' }">
        <div class="table-foot" :style="{ borderTop: 0 }">
          <span>证照记录</span>
          <span>共 {{ profile.certificates.length }} 条 · 证照维护见「人事管理 / 证照管理」</span>
        </div>
        <table class="data-table dense">
          <thead>
            <tr>
              <th>类型</th>
              <th>证照编号</th>
              <th>发证机构</th>
              <th>有效期</th>
              <th>剩余天数</th>
            </tr>
          </thead>
          <tbody>
            <template v-if="profile.certificates.length">
              <tr v-for="c in profile.certificates" :key="c.id">
                <td>{{ CERT_TYPE_LABEL[c.certType] }}</td>
                <td><span class="num">{{ c.certNo ?? '—' }}</span></td>
                <td>{{ c.issuer ?? '—' }}</td>
                <td><span class="num">{{ c.validFrom ?? '—' }} ~ {{ c.validTo ?? '—' }}</span></td>
                <td>
                  <span v-if="c.remainingDays === null" class="status-text muted">无到期日</span>
                  <span v-else class="num" :style="c.remainingDays < 0 ? { color: 'var(--red)' } : undefined">
                    {{ c.remainingDays < 0 ? `已过期 ${Math.abs(c.remainingDays)} 天` : `${c.remainingDays} 天` }}
                  </span>
                </td>
              </tr>
            </template>
            <tr v-else>
              <td colspan="5"><div class="table-empty">该员工还没有登记证照</div></td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </section>
</template>