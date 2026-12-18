<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { createCertificate, expiringCertificates, listCertificates, updateCertificate } from '@/api/hr'
import type { CertType, CertificateSaveCmd, CertificateVO } from '@/api/types'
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

const EXPIRY_FILTERS: { days: number; label: string }[] = [
  { days: 0, label: '全部台账' },
  { days: 30, label: '30 天内到期' },
  { days: 15, label: '15 天内到期' },
  { days: 7, label: '7 天内到期' },
]

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

interface CertFormState {
  employeeId: string
  certType: CertType
  certNo: string
  issuer: string
  validFrom: string
  validTo: string
  attachment: string
}

function formOf(cert?: CertificateVO): CertFormState {
  if (!cert) {
    return { employeeId: '', certType: 'HEALTH', certNo: '', issuer: '', validFrom: '', validTo: '', attachment: '' }
  }
  return {
    employeeId: cert.employeeId,
    certType: cert.certType,
    certNo: cert.certNo ?? '',
    issuer: cert.issuer ?? '',
    validFrom: cert.validFrom ?? '',
    validTo: cert.validTo ?? '',
    attachment: cert.attachment ?? '',
  }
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

const days = ref(0)
const empFilter = ref('')
const list = ref<CertificateVO[]>([])
const loading = ref(true)
const error = ref('')
const formOpen = ref<{ cert?: CertificateVO } | null>(null)

const certForm = reactive<CertFormState>(formOf())
const certErr = ref<Record<string, string>>({})
const certSaving = ref(false)

async function load() {
  loading.value = true
  try {
    let rows: CertificateVO[]
    if (empFilter.value) {
      rows = await listCertificates(empFilter.value)
      if (days.value > 0) rows = rows.filter((c) => c.remainingDays !== null && c.remainingDays <= days.value)
    } else if (days.value > 0) {
      rows = await expiringCertificates(days.value, storeId.value || undefined)
    } else {
      rows = await listCertificates()
    }
    list.value = rows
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
watch([empFilter, days, storeId], () => void load(), { immediate: true })

const soon30 = computed(() => list.value.filter((c) => c.remainingDays !== null && c.remainingDays >= 0 && c.remainingDays <= 30).length)
const expired = computed(() => list.value.filter((c) => c.remainingDays !== null && c.remainingDays < 0).length)
const noDeadline = computed(() => list.value.filter((c) => c.remainingDays === null).length)

function openCertForm(cert?: CertificateVO) {
  Object.assign(certForm, formOf(cert))
  certErr.value = {}
  certSaving.value = false
  formOpen.value = { cert }
}

function closeCertForm() {
  formOpen.value = null
}

function setCertField<K extends keyof CertFormState>(k: K, v: CertFormState[K]) {
  certForm[k] = v
  certErr.value = { ...certErr.value, [k]: '' }
}

async function submitCert() {
  const cert = formOpen.value?.cert
  const next: Record<string, string> = {}
  if (!certForm.employeeId) next.employeeId = '请选择员工'
  if (!certForm.certNo.trim()) next.certNo = '请填写证照编号'
  if (certForm.validFrom && certForm.validTo && certForm.validFrom > certForm.validTo) next.validTo = '有效期结束不能早于开始'
  if (Object.keys(next).length) {
    certErr.value = next
    return
  }
  certSaving.value = true
  try {
    const cmd: CertificateSaveCmd = {
      employeeId: certForm.employeeId,
      certType: certForm.certType,
      certNo: certForm.certNo.trim(),
      issuer: certForm.issuer.trim() || undefined,
      validFrom: certForm.validFrom || undefined,
      validTo: certForm.validTo || undefined,
      attachment: certForm.attachment.trim() || undefined,
    }
    if (cert) await updateCertificate(cert.id, cmd)
    else await createCertificate(cmd)
    appStore.showToast(cert ? '已更新证照' : '已登记证照')
    formOpen.value = null
    await load()
  } catch (e) {
    appStore.showToast(errText(e), true)
  } finally {
    certSaving.value = false
  }
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">HR · CERTIFICATE</p>
        <h1 class="page-title">证照。</h1>
        <p class="page-desc">
          健康证、入职材料、培训证书统一台账。剩余天数为负数即已过期，过期健康证不得排班上岗。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          台账 <b>{{ list.length }}</b> 条 · 30 天内到期 {{ soon30 }}
        </div>
        <button v-if="appStore.can('hr:cert')" class="btn btn-primary" @click="openCertForm()">
          <Icon name="i-plus" />
          登记证照
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>当前台账</span>
        <b>{{ list.length }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>30 天内到期</span>
        <b>{{ soon30 }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>已过期</span>
        <b :style="expired ? { color: 'var(--red)' } : undefined">{{ expired }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>无到期日</span>
        <b>{{ noDeadline }}<small>条</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          v-for="f in EXPIRY_FILTERS"
          :key="f.days"
          :class="'filter-chip ' + (days === f.days ? 'active' : '')"
          @click="days = f.days"
        >
          {{ f.label }}
        </button>
      </div>
      <div class="filter-tools">
        <select v-model="empFilter" class="field" :style="{ width: '150px', height: '34px' }">
          <option value="">全部员工</option>
          <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
        </select>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" :style="{ minWidth: '1020px' }">
        <thead>
          <tr>
            <th>员工</th>
            <th>类型</th>
            <th>证照编号</th>
            <th>发证机构</th>
            <th>有效期</th>
            <th>剩余天数</th>
            <th>附件</th>
            <th :style="{ textAlign: 'right' }">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="8"><div class="table-empty">正在加载证照台账…</div></td>
          </tr>
          <tr v-else-if="error">
            <td colspan="8"><div class="table-empty">{{ error }}</div></td>
          </tr>
          <template v-else-if="list.length">
            <tr v-for="c in list" :key="c.id">
              <td><b>{{ empOptions.find((e) => e.id === c.employeeId)?.name ?? c.employeeId }}</b></td>
              <td>{{ CERT_TYPE_LABEL[c.certType] }}</td>
              <td><span class="num">{{ c.certNo ?? '—' }}</span></td>
              <td>{{ c.issuer ?? '—' }}</td>
              <td><span class="num">{{ c.validFrom ?? '—' }} ~ {{ c.validTo ?? '—' }}</span></td>
              <td>
                <span v-if="c.remainingDays === null" class="status-text muted">无到期日</span>
                <span
                  v-else
                  class="num"
                  :style="c.remainingDays < 0 ? { color: 'var(--red)' } : c.remainingDays <= 30 ? { color: 'var(--amber)' } : undefined"
                >
                  {{ c.remainingDays < 0 ? `已过期 ${Math.abs(c.remainingDays)} 天` : `${c.remainingDays} 天` }}
                </span>
              </td>
              <td><span :style="{ fontSize: '10px', color: 'var(--muted)' }">{{ c.attachment ?? '—' }}</span></td>
              <td>
                <div class="row-actions">
                  <button v-if="appStore.can('hr:cert')" class="action-link" @click="openCertForm(c)">编辑</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td colspan="8"><div class="table-empty">没有匹配的证照，换个筛选条件试试</div></td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 {{ list.length }} 条 · 剩余天数由后端按有效期计算</span>
        <span>已过期证照在排班与考勤中阻断上岗</span>
      </div>
    </div>

    <ModalShell v-if="formOpen" :on-close="closeCertForm" width="min(680px,100%)">
      <ModalHead
        :kicker="formOpen.cert ? 'CERTIFICATE · UPDATE' : 'CERTIFICATE · CREATE'"
        :title="formOpen.cert ? '编辑证照' : '登记证照'"
        sub="证照到期前 30 天进入预警；健康证过期会阻断上岗排班。"
        :on-close="closeCertForm"
      />
      <div class="modal-body">
        <div class="form-block">
          <div class="form-cols">
            <div>
              <label class="field-label">员工 *</label>
              <select
                :value="certForm.employeeId"
                class="field"
                :disabled="Boolean(formOpen.cert)"
                @change="setCertField('employeeId', ($event.target as HTMLSelectElement).value)"
              >
                <option value="">请选择员工</option>
                <option v-for="e in empOptions" :key="e.id" :value="e.id">{{ e.name }}</option>
              </select>
              <span class="field-err">{{ certErr.employeeId }}</span>
            </div>
            <div>
              <label class="field-label">证照类型</label>
              <select
                :value="certForm.certType"
                class="field"
                @change="setCertField('certType', ($event.target as HTMLSelectElement).value as CertType)"
              >
                <option v-for="(label, k) in CERT_TYPE_LABEL" :key="k" :value="k">{{ label }}</option>
              </select>
            </div>
            <div>
              <label class="field-label">证照编号 *</label>
              <input :value="certForm.certNo" class="field" placeholder="如 HJ20261108001" @input="setCertField('certNo', ($event.target as HTMLInputElement).value)" />
              <span class="field-err">{{ certErr.certNo }}</span>
            </div>
            <div>
              <label class="field-label">发证机构</label>
              <input :value="certForm.issuer" class="field" placeholder="如 市疾控中心" @input="setCertField('issuer', ($event.target as HTMLInputElement).value)" />
            </div>
            <div>
              <label class="field-label">有效期开始</label>
              <input :value="certForm.validFrom" class="field" type="date" @input="setCertField('validFrom', ($event.target as HTMLInputElement).value)" />
            </div>
            <div>
              <label class="field-label">有效期结束</label>
              <input :value="certForm.validTo" class="field" type="date" @input="setCertField('validTo', ($event.target as HTMLInputElement).value)" />
              <span class="field-err">{{ certErr.validTo }}</span>
            </div>
          </div>
          <div>
            <label class="field-label">附件（扫描件 URL / 编号）</label>
            <input :value="certForm.attachment" class="field" placeholder="健康证正反面扫描件" @input="setCertField('attachment', ($event.target as HTMLInputElement).value)" />
          </div>
        </div>
      </div>
      <ModalFoot note="保存后按有效期自动计算剩余天数">
        <button class="btn btn-ghost" :disabled="certSaving" @click="closeCertForm">取消</button>
        <button class="btn btn-primary" :disabled="certSaving" @click="void submitCert()">
          {{ certSaving ? '保存中…' : '保存证照' }}
        </button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>