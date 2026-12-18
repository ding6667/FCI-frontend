<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">AUDIT TRAIL · SYS #23</p>
        <h1 class="page-title">操作日志。</h1>
        <p class="page-desc">
          只读、不可编辑、不可删除。敏感动作的「谁、何时、改了什么」都落在这里，是门店对账与追责的依据。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          共 <b>{{ admin.logs.length }}</b> 条 · 今日 {{ todayCount }} 条
        </div>
        <button class="btn btn-ghost" @click="onPrint">
          <Icon name="i-print" />
          打印当前视图
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>日志总数</span>
        <b>{{ admin.logs.length }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>今日操作</span>
        <b>{{ todayCount }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>员工档案类</span>
        <b>{{ empCount }}<small>条</small></b>
      </div>
      <div class="member-stat">
        <span>审批类</span>
        <b>{{ approvalCount }}<small>条</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          v-for="m in MODULES"
          :key="m"
          :class="`filter-chip ${module === m ? 'active' : ''}`"
          @click="onModule(m)"
        >
          {{ m }}
          <span>{{ countOfModule(m) }}</span>
        </button>
      </div>
      <div class="filter-tools">
        <select
          class="field"
          style="width: 132px; height: 34px"
          v-model="action"
          @change="page = 1"
        >
          <option value="全部">全部动作</option>
          <option v-for="a in actions" :key="a" :value="a">{{ ACTION_LABEL[a] ?? a }}</option>
        </select>
        <div class="search-field" style="width: 236px">
          <Icon name="i-search" />
          <input
            class="field"
            style="height: 34px"
            placeholder="搜索对象 / 操作人"
            v-model="keyword"
            @input="page = 1"
          />
        </div>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" style="min-width: 940px">
        <thead>
          <tr>
            <th>时间</th>
            <th>操作人</th>
            <th>模块</th>
            <th>动作</th>
            <th>对象</th>
            <th>IP</th>
            <th style="text-align: right">详情</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="rows.length">
            <tr v-for="l in rows" :key="l.id">
              <td>
                <span class="num" style="font-size: 9.5px">{{ l.createTime }}</span>
              </td>
              <td>{{ empName.get(l.operatorEmpId ?? '') ?? '系统' }}</td>
              <td>{{ l.module }}</td>
              <td>
                <span class="tag tag-soft">{{ ACTION_LABEL[l.action] ?? l.action }}</span>
                <span class="sub">{{ l.action }}</span>
              </td>
              <td>
                <span class="num">{{ l.targetId ?? '—' }}</span>
                <span class="sub">{{ l.targetType ?? '' }}</span>
              </td>
              <td>
                <span class="num" style="font-size: 9.5px">{{ l.clientIp ?? '—' }}</span>
              </td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="detail = l.id">查看变更</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td :colspan="7">
              <div class="table-empty">没有匹配的日志</div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="pager">
        <span>
          共 <b style="color: var(--ink-soft)">{{ list.length }}</b> 条 · 第 {{ safePage }}/{{ pages }} 页 ·
          建议各地保存 ≥ 6 个月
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

    <LogDetailModal v-if="detail" :log-id="detail" :on-close="closeDetail" />
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { LogDetailModal } from '@/features/admin/modals.vue'
import { ACTION_LABEL } from '@/data/adminMock'
import { useAdminStore } from '@/store/useAdminStore'

const MODULES = ['全部', '员工档案', '角色权限', '审批']
const PAGE_SIZE = 10

const todayStr = () => {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

const admin = useAdminStore()

const module = ref('全部')
const action = ref('全部')
const keyword = ref('')
const page = ref(1)
const detail = ref<string | null>(null)

const empName = computed(() => {
  const map = new Map<string, string>()
  admin.employees.forEach((e) => map.set(e.id, `${e.empName}（${e.empNo}）`))
  return map
})

const actions = computed(() => Array.from(new Set(admin.logs.map((l) => l.action))))

const kw = computed(() => keyword.value.trim().toLowerCase())
const list = computed(() =>
  admin.logs
    .filter((l) => {
      const modOK = module.value === '全部' || l.module === module.value
      const actOK = action.value === '全部' || l.action === action.value
      const kwOK =
        !kw.value ||
        (l.targetId ?? '').toLowerCase().includes(kw.value) ||
        (empName.value.get(l.operatorEmpId ?? '') ?? '').toLowerCase().includes(kw.value) ||
        l.action.toLowerCase().includes(kw.value)
      return modOK && actOK && kwOK
    })
    .sort((a, b) => (a.createTime < b.createTime ? 1 : -1)),
)

const pages = computed(() => Math.max(1, Math.ceil(list.value.length / PAGE_SIZE)))
const safePage = computed(() => Math.min(page.value, pages.value))
const rows = computed(() =>
  list.value.slice((safePage.value - 1) * PAGE_SIZE, safePage.value * PAGE_SIZE),
)
const pageNumbers = computed(() => Array.from({ length: pages.value }, (_, i) => i + 1))

const today = todayStr()
const todayCount = computed(() => admin.logs.filter((l) => l.createTime.startsWith(today)).length)
const empCount = computed(() => admin.logs.filter((l) => l.module === '员工档案').length)
const approvalCount = computed(() => admin.logs.filter((l) => l.module === '审批').length)

const countOfModule = (m: string) =>
  m === '全部' ? admin.logs.length : admin.logs.filter((l) => l.module === m).length

const onModule = (m: string) => {
  module.value = m
  page.value = 1
}

const onPrint = () => {
  window.print()
}

const closeDetail = () => {
  detail.value = null
}
</script>