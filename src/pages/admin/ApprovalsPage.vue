<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">APPROVAL DESK · SYS #19 — #22</p>
        <h1 class="page-title">审批中心。</h1>
        <p class="page-desc">
          一套审批能力服务所有敏感动作：改价、报损、退款、改重、采购。额度内系统自动放行，超出才进这里。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          待审 <b>{{ pending.length }} 笔</b> · 涉及 ¥{{ money(pendingAmount) }}
        </div>
        <button class="btn btn-ghost" @click="onOnlyPending">
          <Icon name="i-filter" />
          只看待办
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>待审</span>
        <b>{{ pending.length }}<small>笔</small></b>
      </div>
      <div class="member-stat">
        <span>待审金额</span>
        <b>¥{{ money(pendingAmount) }}</b>
      </div>
      <div class="member-stat">
        <span>已通过</span>
        <b>{{ passed }}<small>笔</small></b>
      </div>
      <div class="member-stat">
        <span>已驳回</span>
        <b>{{ rejected }}<small>笔</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="seg">
        <button
          v-for="s in SEGS"
          :key="s.key"
          :class="seg === s.key ? 'on' : ''"
          @click="seg = s.key"
        >
          {{ s.label }}
          <em>{{ countOfSeg(s) }}</em>
        </button>
      </div>
      <div class="filter-tools">
        <select class="field" style="width: 132px; height: 34px" v-model="bizType">
          <option value="全部">全部业务</option>
          <option v-for="b in BIZ_TYPES" :key="b" :value="b">{{ BIZ_LABEL[b] }}</option>
        </select>
        <div class="search-field" style="width: 236px">
          <Icon name="i-search" />
          <input
            class="field"
            style="height: 34px"
            placeholder="搜索单号 / 业务单号 / 申请人"
            v-model="keyword"
          />
        </div>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" style="min-width: 1020px">
        <thead>
          <tr>
            <th>审批单号</th>
            <th>业务</th>
            <th>业务单号</th>
            <th>申请人</th>
            <th>申请金额</th>
            <th>层级</th>
            <th>状态</th>
            <th>提交时间</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="list.length">
            <tr v-for="a in list" :key="a.approvalNo">
              <td>
                <span class="num">{{ a.approvalNo }}</span>
              </td>
              <td>
                <span
                  :class="`tag ${a.bizType === 'WASTE' || a.bizType === 'REFUND' ? 'tag-orange' : 'tag-soft'}`"
                >
                  {{ BIZ_LABEL[a.bizType] ?? a.bizType }}
                </span>
              </td>
              <td>
                <span class="num">{{ a.bizNo ?? a.bizId }}</span>
              </td>
              <td>{{ a.applyEmpName ?? a.applyEmpId }}</td>
              <td>
                <span class="num">¥{{ money(a.applyAmount) }}</span>
              </td>
              <td>
                <span class="sub" style="margin-top: 0">{{ a.needLevel === 1 ? '额度内' : '需上级' }}</span>
              </td>
              <td>
                <span :class="`tag ${a.approveResult === 1 ? 'tag-green' : a.approveResult === 2 ? 'tag-red' : 'tag-amber'}`">
                  {{ APPROVE_LABEL[a.approveResult] }}
                </span>
                <span v-if="a.approveRemark" class="sub">{{ a.approveRemark }}</span>
              </td>
              <td>
                <span class="num" style="font-size: 9.5px">{{ a.createTime }}</span>
                <span v-if="a.approverEmpName" class="sub">审批人 {{ a.approverEmpName }}</span>
              </td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="detail = a.approvalNo">详情</button>
                  <template v-if="canDecide(a)">
                    <button class="action-link" @click="decide = { no: a.approvalNo, initial: 'PASS' }">
                      通过
                    </button>
                    <button class="action-link red" @click="decide = { no: a.approvalNo, initial: 'REJECT' }">
                      驳回
                    </button>
                  </template>
                  <span v-else-if="a.approveResult === 0" class="sub" style="margin-top: 0">
                    待 {{ a.approverEmpName ?? '指定审批人' }} 处理
                  </span>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td :colspan="9">
              <div class="table-empty">
                {{ seg === 'pending' ? '当前没有待办，额度内的申请已被系统自动放行' : '没有匹配的审批记录' }}
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 {{ list.length }} 条 · 驳回必须填写理由并通知申请人</span>
        <span>bizType + bizId 幂等，重复提交返回原单号</span>
      </div>
    </div>

    <ApprovalDecideModal
      v-if="decide"
      :approval-no="decide.no"
      :initial="decide.initial"
      :on-close="closeDecide"
    />
    <ApprovalDetailModal v-if="detail" :approval-no="detail" :on-close="closeDetail" />
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { ApprovalDecideModal, ApprovalDetailModal } from '@/features/admin/modals.vue'
import { APPROVE_LABEL, BIZ_LABEL } from '@/data/adminMock'
import { money } from '@/lib/format'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

type Seg = 'pending' | 'passed' | 'rejected' | 'all'

const SEGS: { key: Seg; label: string; value: number | null }[] = [
  { key: 'pending', label: '待审', value: 0 },
  { key: 'passed', label: '已通过', value: 1 },
  { key: 'rejected', label: '已驳回', value: 2 },
  { key: 'all', label: '全部', value: null },
]

const BIZ_TYPES = ['PRICE', 'WASTE', 'REFUND', 'RETURN', 'WEIGHT', 'TRANSFER', 'PURCHASE', 'EXPIRY', 'INVOICE']

const admin = useAdminStore()
const app = useAppStore()
const can = (code: string) => app.can(code)
const me = computed(() => app.employee.id)

const seg = ref<Seg>('pending')
const bizType = ref('全部')
const keyword = ref('')
const decide = ref<{ no: string; initial: 'PASS' | 'REJECT' } | null>(null)
const detail = ref<string | null>(null)

const active = computed(() => SEGS.find((s) => s.key === seg.value))
const kw = computed(() => keyword.value.trim().toLowerCase())

const list = computed(() =>
  admin.approvals
    .filter((a) => {
      const segOK = active.value?.value == null || a.approveResult === active.value.value
      const bizOK = bizType.value === '全部' || a.bizType === bizType.value
      const kwOK =
        !kw.value ||
        a.approvalNo.toLowerCase().includes(kw.value) ||
        (a.bizNo ?? '').toLowerCase().includes(kw.value) ||
        (a.applyEmpName ?? '').includes(kw.value)
      return segOK && bizOK && kwOK
    })
    .sort((a, b) => (a.createTime < b.createTime ? 1 : -1)),
)

const pending = computed(() => admin.approvals.filter((a) => a.approveResult === 0))
// 后端只允许指定审批人裁决（APR_002），非本人待办不展示「通过/驳回」
const canDecide = (a: (typeof admin.approvals)[number]) =>
  a.approveResult === 0 &&
  can('approval:decide') &&
  (a.approverEmpId ?? me.value) === me.value
const pendingAmount = computed(() => pending.value.reduce((sum, a) => sum + a.applyAmount, 0))
const passed = computed(() => admin.approvals.filter((a) => a.approveResult === 1).length)
const rejected = computed(() => admin.approvals.filter((a) => a.approveResult === 2).length)

const countOfSeg = (s: { value: number | null }) =>
  s.value == null ? admin.approvals.length : admin.approvals.filter((a) => a.approveResult === s.value).length

const onOnlyPending = () => {
  seg.value = 'pending'
  bizType.value = '全部'
  keyword.value = ''
}

const closeDecide = () => {
  decide.value = null
}
const closeDetail = () => {
  detail.value = null
}
</script>