<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">STAFF · SYS #4 — #12</p>
        <h1 class="page-title">员工。</h1>
        <p class="page-desc">
          工号即身份：登录、审批额度、操作留痕都挂在同一条档案上。离职为终态，冻结可逆。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          在职 <b>{{ onDuty }} 人</b> · 本店编制 {{ admin.employees.length }}
        </div>
        <button v-if="can('employee:add')" class="btn btn-primary" @click="modal = { kind: 'form' }">
          <Icon name="i-plus" />
          员工入职
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>在职</span>
        <b>{{ onDuty }}<small>人</small></b>
      </div>
      <div class="member-stat">
        <span>冻结中</span>
        <b>{{ frozen }}<small>人</small></b>
      </div>
      <div class="member-stat">
        <span>已离职</span>
        <b>{{ left }}<small>人</small></b>
      </div>
      <div class="member-stat">
        <span>健康证 30 天内到期</span>
        <b>{{ certSoon }}<small>人</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          v-for="f in STATUS_FILTERS"
          :key="f.key"
          :class="`filter-chip ${status === f.key ? 'active' : ''}`"
          @click="onFilter(f.key)"
        >
          {{ f.key }}
          <span>{{ countOfFilter(f) }}</span>
        </button>
      </div>
      <div class="filter-tools">
        <select class="field" style="width: 132px; height: 34px" :value="jobTitle" @change="onJobTitleChange">
          <option value="全部">全部岗位</option>
          <option v-for="t in jobTitles" :key="t" :value="t">{{ t }}</option>
        </select>
        <div class="search-field" style="width: 240px">
          <Icon name="i-search" />
          <input
            class="field"
            style="height: 34px"
            placeholder="搜索姓名 / 工号 / 手机号 / 账号"
            v-model="keyword"
            @input="onKeywordInput"
          />
        </div>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" style="min-width: 1060px">
        <thead>
          <tr>
            <th>员工</th>
            <th>工号 / 账号</th>
            <th>门店 · 岗位</th>
            <th>角色</th>
            <th>审批额度</th>
            <th>健康证</th>
            <th>状态</th>
            <th>最近登录</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="rows.length">
            <tr v-for="e in rows" :key="e.id">
              <td>
                <div class="member-cell">
                  <span class="mc-avatar">{{ e.empName.slice(0, 1) }}</span>
                  <div>
                    <b>{{ e.empName }}</b>
                    <span>{{ maskPhone(e.phone) }}</span>
                  </div>
                </div>
              </td>
              <td>
                <span class="num">{{ e.empNo }}</span>
                <span class="sub">{{ e.loginName }}</span>
              </td>
              <td>
                {{ e.jobTitle ?? '—' }}
                <span class="sub">{{ e.storeName ?? '区域' }}</span>
              </td>
              <td>
                <div class="tag-row">
                  <template v-if="e.roles.length">
                    <span v-for="r in e.roles" :key="r.id" class="tag-mini">{{ r.roleName }}</span>
                  </template>
                  <span v-else class="status-text muted">未分配</span>
                </div>
              </td>
              <td>
                <span class="num">{{
                  e.approvalLimit ? `¥${e.approvalLimit.toLocaleString('zh-CN')}` : '无额度'
                }}</span>
                <span class="sub">{{ e.approvalLimit ? '额度内自动放行' : '笔笔需审批' }}</span>
              </td>
              <td>
                <span class="num" :style="isSoon(e) ? { color: 'var(--red)' } : undefined">
                  {{ e.healthCertExpire ?? '—' }}
                </span>
                <span class="sub">{{ e.healthCertNo ?? '未登记' }}</span>
              </td>
              <td>
                <span :class="statusTagClass(e.status)">{{ STATUS_LABEL[e.status] }}</span>
              </td>
              <td>
                <span class="num" style="font-size: 9.5px">{{ e.lastLoginTime ?? '从未登录' }}</span>
              </td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="modal = { kind: 'detail', empId: e.id }">详情</button>
                  <button
                    v-if="can('employee:edit')"
                    class="action-link"
                    @click="modal = { kind: 'form', empId: e.id }"
                  >
                    编辑
                  </button>
                  <button
                    v-if="can('employee:grant')"
                    class="action-link"
                    @click="modal = { kind: 'roles', empId: e.id }"
                  >
                    角色
                  </button>
                  <button
                    v-if="can('employee:quota')"
                    class="action-link warn"
                    @click="modal = { kind: 'quota', empId: e.id }"
                  >
                    额度
                  </button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td :colspan="9">
              <div class="table-empty">没有匹配的员工，换个筛选条件试试</div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="pager">
        <span>
          共 <b style="color: var(--ink-soft)">{{ list.length }}</b> 人 · 第 {{ safePage }}/{{ pages }} 页 ·
          变更全部写入审计日志
        </span>
        <div class="pager-btns">
          <button :disabled="safePage <= 1" @click="page = safePage - 1">上一页</button>
          <button
            v-for="p in pageNumbers"
            :key="p"
            :class="p === safePage ? 'on' : ''"
            @click="page = p"
          >
            {{ p }}
          </button>
          <button :disabled="safePage >= pages" @click="page = safePage + 1">下一页</button>
        </div>
      </div>
    </div>

    <EmployeeFormModal v-if="modal?.kind === 'form'" :emp-id="modal.empId" :on-close="close" />
    <EmployeeDetailModal
      v-if="modal?.kind === 'detail'"
      :emp-id="modal.empId"
      :on-close="close"
      :can="can"
      :on-action="onDetailAction"
    />
    <ResetPwdModal v-if="modal?.kind === 'reset'" :emp-id="modal.empId" :on-close="close" />
    <QuotaModal v-if="modal?.kind === 'quota'" :emp-id="modal.empId" :on-close="close" />
    <RoleAssignModal v-if="modal?.kind === 'roles'" :emp-id="modal.empId" :on-close="close" />
    <EmployeeStatusModal
      v-if="modal?.kind === 'status'"
      :emp-id="modal.empId"
      :mode="modal.mode"
      :on-close="close"
    />
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import {
  EmployeeDetailModal,
  EmployeeFormModal,
  EmployeeStatusModal,
  QuotaModal,
  ResetPwdModal,
  RoleAssignModal,
  type EmployeeAction,
} from '@/features/admin/modals.vue'
import { STATUS_LABEL } from '@/data/adminMock'
import { maskPhone } from '@/lib/format'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

type EmpModal =
  | { kind: 'form'; empId?: string }
  | { kind: 'detail'; empId: string }
  | { kind: 'reset'; empId: string }
  | { kind: 'quota'; empId: string }
  | { kind: 'roles'; empId: string }
  | { kind: 'status'; empId: string; mode: 'freeze' | 'unfreeze' | 'leave' }

const STATUS_FILTERS = [
  { key: '全部', value: null as number | null },
  { key: '在职', value: 1 as number | null },
  { key: '冻结', value: 2 as number | null },
  { key: '离职', value: 0 as number | null },
]

const PAGE_SIZE = 8

const admin = useAdminStore()
const app = useAppStore()
const can = (code: string) => app.can(code)

const modal = ref<EmpModal | null>(null)
const status = ref('全部')
const jobTitle = ref('全部')
const keyword = ref('')
const page = ref(1)

const close = () => {
  modal.value = null
}

const jobTitles = computed(() =>
  Array.from(new Set(admin.employees.map((e) => e.jobTitle).filter((t): t is string => Boolean(t)))),
)

const active = computed(() => STATUS_FILTERS.find((f) => f.key === status.value))
const kw = computed(() => keyword.value.trim().toLowerCase())

const list = computed(() =>
  admin.employees.filter((e) => {
    const statusOK = active.value?.value == null || e.status === active.value.value
    const jobOK = jobTitle.value === '全部' || e.jobTitle === jobTitle.value
    const kwOK =
      !kw.value ||
      e.empName.toLowerCase().includes(kw.value) ||
      e.empNo.includes(kw.value) ||
      e.phone.includes(kw.value) ||
      e.loginName.toLowerCase().includes(kw.value)
    return statusOK && jobOK && kwOK
  }),
)

const pages = computed(() => Math.max(1, Math.ceil(list.value.length / PAGE_SIZE)))
const safePage = computed(() => Math.min(page.value, pages.value))
const rows = computed(() =>
  list.value.slice((safePage.value - 1) * PAGE_SIZE, safePage.value * PAGE_SIZE),
)
const pageNumbers = computed(() => Array.from({ length: pages.value }, (_, i) => i + 1))

const onCardAction = (empId: string, action: EmployeeAction) => {
  if (action === 'leave' || action === 'freeze' || action === 'unfreeze') {
    modal.value = { kind: 'status', empId, mode: action }
  } else if (action === 'reset') {
    modal.value = { kind: 'reset', empId }
  } else if (action === 'quota') {
    modal.value = { kind: 'quota', empId }
  } else if (action === 'roles') {
    modal.value = { kind: 'roles', empId }
  } else {
    modal.value = { kind: 'form', empId }
  }
}

const onDetailAction = (action: EmployeeAction) => {
  const current = modal.value
  if (current?.kind === 'detail') onCardAction(current.empId, action)
}

const onFilter = (key: string) => {
  status.value = key
  page.value = 1
}

const onJobTitleChange = (e: Event) => {
  jobTitle.value = (e.target as HTMLSelectElement).value
  page.value = 1
}

const onKeywordInput = () => {
  page.value = 1
}

const onDuty = computed(() => admin.employees.filter((e) => e.status === 1).length)
const frozen = computed(() => admin.employees.filter((e) => e.status === 2).length)
const left = computed(() => admin.employees.filter((e) => e.status === 0).length)

const certSoon = computed(
  () =>
    admin.employees.filter((e) => {
      if (!e.healthCertExpire || e.status !== 1) return false
      const days = (new Date(e.healthCertExpire).getTime() - Date.now()) / 86400000
      return days <= 30
    }).length,
)

const countOfFilter = (f: { value: number | null }) =>
  f.value == null ? admin.employees.length : admin.employees.filter((e) => e.status === f.value).length

const isSoon = (e: { healthCertExpire?: string | null; status: number }) =>
  Boolean(e.healthCertExpire) &&
  e.status === 1 &&
  (new Date(e.healthCertExpire as string).getTime() - Date.now()) / 86400000 <= 30

const statusTagClass = (s: number) =>
  `tag ${s === 1 ? 'tag-green' : s === 2 ? 'tag-amber' : 'tag-soft'}`
</script>