<script lang="ts">
interface NavLeaf {
  path: string
  label: string
  icon: string
  /** 入口所需权限点（C-SEED@1）；无权限则隐藏，见 employee-api.md §2.5 */
  perm?: string
}

/** 侧栏二级结构：一级是「系统」，点开才展开下面的作业页面 */
interface NavGroup {
  id: string
  label: string
  icon: string
  /** 标题自身的落地页；没有落地页的一级（人员）只负责折叠 */
  path?: string
  children: NavLeaf[]
}

const NAV_GROUPS: NavGroup[] = [
  {
    id: 'work',
    label: '工作台',
    icon: 'i-dash',
    path: '/app/dashboard',
    children: [
      { path: '/app/dashboard', label: '工作台总览', icon: 'i-dash' },
      { path: '/app/pos', label: '收银台', icon: 'i-pos', perm: 'store:counter' },
      { path: '/app/expiry', label: '临期处置', icon: 'i-expiry', perm: 'art:price:change' },
      { path: '/app/ext-tools', label: '扩展能力中心', icon: 'i-box' },
    ],
  },
  {
    id: 'staff',
    label: '人员',
    icon: 'i-user',
    children: [
      { path: '/app/admin/employees', label: '员工', icon: 'i-user', perm: 'employee:list' },
    ],
  },
  {
    id: 'hr',
    label: '人事管理',
    icon: 'i-user',
    children: [
      { path: '/app/hr/shifts', label: '班次管理', icon: 'i-clock', perm: 'hr:shift' },
      { path: '/app/hr/schedules', label: '排班管理', icon: 'i-shift', perm: 'hr:schedule' },
      { path: '/app/hr/attendance', label: '考勤管理', icon: 'i-check', perm: 'hr:attendance' },
      { path: '/app/hr/leaves', label: '请假管理', icon: 'i-receipt', perm: 'hr:leave' },
      { path: '/app/hr/certificates', label: '证照管理', icon: 'i-shield', perm: 'hr:cert' },
      { path: '/app/hr/profile', label: '人事档案', icon: 'i-user', perm: 'employee:edit' },
    ],
  },
  {
    id: 'art',
    label: '商品中心',
    icon: 'i-box',
    children: [
      { path: '/app/manage/products', label: '商品管理', icon: 'i-box', perm: 'art:product:view' },
      { path: '/app/manage/products?tab=pricing', label: '价格与促销', icon: 'i-tag', perm: 'art:price:change' },
      { path: '/app/manage/shelf-positions', label: '陈列管理', icon: 'i-shield', perm: 'art:shelf:view' },
    ],
  },
  {
    id: 'pur',
    label: '采购管理',
    icon: 'i-stock',
    children: [
      { path: '/app/manage/purchase?tab=po', label: '采购订单', icon: 'i-stock', perm: 'pur:po:view' },
      { path: '/app/manage/purchase?tab=supplier', label: '供应商', icon: 'i-tag', perm: 'pur:supplier:view' },
      { path: '/app/manage/purchase?tab=receipt', label: '收货管理', icon: 'i-receipt', perm: 'pur:receipt:view' },
    ],
  },
  {
    id: 'stk',
    label: '库存管理',
    icon: 'i-stock',
    children: [
      { path: '/app/inventory', label: '库存台账', icon: 'i-stock', perm: 'stk:inventory:view' },
      { path: '/app/inventory-batches', label: '批次效期', icon: 'i-expiry', perm: 'stk:batch:view' },
      { path: '/app/stocktake', label: '库存盘点', icon: 'i-check', perm: 'stk:stocktake:view' },
      { path: '/app/transfer', label: '库存调拨', icon: 'i-shift', perm: 'stk:transfer:view' },
      { path: '/app/waste-records', label: '报损登记', icon: 'i-receipt', perm: 'stk:waste:view' },
    ],
  },
  {
    id: 'store',
    label: '门店运营',
    icon: 'i-shield',
    children: [
      { path: '/app/store/profile', label: '门店档案', icon: 'i-shield', perm: 'store:store' },
      { path: '/app/pos', label: '收银台', icon: 'i-pos', perm: 'store:counter' },
      { path: '/app/store/shifts', label: '班次交接', icon: 'i-clock', perm: 'store:handover' },
      { path: '/app/store/settlements', label: '日结与称重', icon: 'i-dash', perm: 'store:settlement' },
      { path: '/app/ledger?tab=license', label: '门店证照', icon: 'i-receipt', perm: 'store:license' },
      { path: '/app/ledger?tab=inspection', label: '食安台账', icon: 'i-check', perm: 'store:food-safety' },
      { path: '/app/reservations', label: '预订单', icon: 'i-clock', perm: 'store:reservation' },
    ],
  },
  {
    id: 'omp',
    label: '线上商城',
    icon: 'i-tag',
    children: [
      { path: '/app/omp/platforms', label: '平台管理', icon: 'i-tag', perm: 'omp:platform' },
      { path: '/app/omp/channel-allocs', label: '渠道分配', icon: 'i-stock', perm: 'omp:alloc' },
      { path: '/app/omp/reviews', label: '平台评价', icon: 'i-receipt', perm: 'omp:review' },
    ],
  },
  {
    id: 'oms',
    label: '订单中心',
    icon: 'i-orders',
    children: [
      { path: '/app/orders', label: '订单管理', icon: 'i-orders', perm: 'oms:order:view' },
      { path: '/app/after-sales', label: '售后服务', icon: 'i-shield', perm: 'oms:after-sale:view' },
      { path: '/app/deliveries', label: '配送履约', icon: 'i-clock', perm: 'oms:delivery:view' },
      { path: '/app/pick-tasks', label: '拣货任务', icon: 'i-check', perm: 'oms:pick:view' },
    ],
  },
  {
    id: 'crm',
    label: '会员营销',
    icon: 'i-members',
    children: [
      { path: '/app/members', label: '会员管理', icon: 'i-members', perm: 'member:view' },
      { path: '/app/manage/marketing?tab=coupons', label: '优惠券', icon: 'i-tag', perm: 'coupon:view' },
      { path: '/app/manage/marketing?tab=promotions', label: '营销触达', icon: 'i-receipt', perm: 'marketing:view' },
    ],
  },
  {
    id: 'fin',
    label: '财务中心',
    icon: 'i-dash',
    children: [
      { path: '/app/fin/cost', label: '成本管理', icon: 'i-box', perm: 'fin:cost:view' },
      { path: '/app/fin/invoices', label: '发票管理', icon: 'i-receipt', perm: 'fin:invoice:view' },
      { path: '/app/fin/payments', label: '收付款', icon: 'i-dash', perm: 'fin:payment:view' },
      { path: '/app/fin/recon', label: '平台对账', icon: 'i-check', perm: 'fin:recon:view' },
      { path: '/app/manage/bi', label: '经营报表', icon: 'i-dash', perm: 'fin:bi:view' },
    ],
  },
  {
    id: 'approval',
    label: '审批待办',
    icon: 'i-shield',
    path: '/app/admin/approvals',
    children: [
      { path: '/app/admin/approvals', label: '待办审批', icon: 'i-shield', perm: 'approval:list' },
    ],
  },
  {
    id: 'system',
    label: '系统管理',
    icon: 'i-shield',
    children: [
      { path: '/app/admin/roles', label: '角色授权', icon: 'i-tag', perm: 'role:list' },
      { path: '/app/admin/permissions', label: '权限点', icon: 'i-box', perm: 'perm:list' },
      { path: '/app/admin/logs', label: '操作日志', icon: 'i-receipt', perm: 'audit:read' },
    ],
  },
]

export const PAGE_TITLE: Record<string, string> = {
  '/app/dashboard': '工作台',
  '/app/pos': '收银台',
  '/app/expiry': '临期处置',
  '/app/orders': '订单履约',
  '/app/inventory': '库存台账',
  '/app/inventory-batches': '批次效期',
  '/app/stocktake': '库存盘点',
  '/app/transfer': '库存调拨',
  '/app/receiving': '到货验收',
  '/app/waste-records': '报损登记',
  '/app/after-sales': '售后服务',
  '/app/reservations': '预订单',
  '/app/ledger': '门店台账',
  '/app/deliveries': '配送履约',
  '/app/pick-tasks': '拣货任务',
  '/app/store/profile': '门店档案',
  '/app/store/shifts': '班次交接',
  '/app/store/settlements': '日结与称重',
  '/app/members': '会员管理',
  '/app/manage/products': '商品管理',
  '/app/manage/marketing': '营销管理',
  '/app/manage/purchase': '采购管理',
  '/app/manage/bi': '经营报表',
  '/app/manage/shelf-positions': '陈列管理',
  '/app/omp/platforms': '平台管理',
  '/app/omp/channel-allocs': '渠道分配',
  '/app/omp/reviews': '平台评价',
  '/app/fin/cost': '成本管理',
  '/app/fin/invoices': '发票管理',
  '/app/fin/payments': '收付款',
  '/app/fin/recon': '平台对账',
  '/app/ext-tools': '扩展能力中心',
  '/app/admin/approvals': '待办审批',
  '/app/admin/employees': '员工管理',
  '/app/admin/roles': '角色授权',
  '/app/admin/permissions': '权限点',
  '/app/admin/logs': '操作日志',
  '/app/hr/shifts': '班次管理',
  '/app/hr/schedules': '排班管理',
  '/app/hr/attendance': '考勤管理',
  '/app/hr/leaves': '请假管理',
  '/app/hr/certificates': '证照管理',
  '/app/hr/profile': '人事档案',
}

/** 当前路由落在哪个一级系统下，用于面包屑与默认展开 */
function groupOf(pathname: string): NavGroup | undefined {
  return NAV_GROUPS.find((g) => g.path === pathname || g.children.some((c) => c.path === pathname))
}
</script>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import Icon from '@/components/Icon.vue'
import ModalHost from '@/components/ModalHost.vue'
import { useNow } from '@/hooks/useNow'
import { nowHM } from '@/lib/format'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const route = useRoute()
const router = useRouter()
const now = useNow()

const store = useAppStore()
const adminStore = useAdminStore()

// 首次进入管理区（员工/角色/权限/审批/日志/人事）时加载服务端真实数据。
// 组件未挂载到管理区前不请求，避免无权限岗位被 403 干扰作业台。
const adminLoaded = ref(false)
function ensureAdminLoaded() {
  const p = route.path
  const inAdminArea = p.startsWith('/app/admin') || p.startsWith('/app/hr')
  if (!inAdminArea || adminLoaded.value) return
  adminLoaded.value = true
  void adminStore.refresh(store.permissions)
}
onMounted(ensureAdminLoaded)
watch(() => route.path, ensureAdminLoaded)

const pendingExpiry = computed(() => store.batches.filter((b) => b.status === '待处置').length)
const pendingOrders = computed(
  () => store.orders.filter((o) => o.status === '待拣货' || o.status === '待打包').length,
)

function badgeOf(path: string): number | null {
  if (path === '/app/expiry') return pendingExpiry.value
  if (path === '/app/orders') return pendingOrders.value
  if (path === '/app/admin/approvals') return adminStore.approvals.filter((a) => a.approveResult === 0).length
  return null
}

function visibleLeaves(group: NavGroup): NavLeaf[] {
  return group.children.filter((item) => !item.perm || store.can(item.perm))
}

const visibleGroups = computed(() => NAV_GROUPS.filter((g) => visibleLeaves(g).length > 0))

// 当前路由所在的一级默认展开；切页时自动展开，不强制收拢用户手动展开的其他组
const openGroups = ref<Record<string, boolean>>(
  (() => {
    const current = groupOf(route.path)
    return current ? { [current.id]: true } : { work: true }
  })(),
)
watch(
  () => route.path,
  (p) => {
    const current = groupOf(p)
    if (!current) return
    if (!openGroups.value[current.id]) openGroups.value = { ...openGroups.value, [current.id]: true }
  },
)

function isGroupOpen(group: NavGroup): boolean {
  return !!openGroups.value[group.id]
}

function isGroupActive(group: NavGroup): boolean {
  return group.path === route.path || visibleLeaves(group).some((l) => l.path === route.path)
}

function toggleGroup(group: NavGroup) {
  openGroups.value = { ...openGroups.value, [group.id]: !openGroups.value[group.id] }
}

function clickGroup(group: NavGroup) {
  // 点名称：进入一级落地页并确保展开，能看到下面的二级系统
  openGroups.value = { ...openGroups.value, [group.id]: true }
  const leaves = visibleLeaves(group)
  // 落地页：一级自身的页面（工作台总览 / 待办审批），无权访问时退回第一个可见子项
  const landingChild = group.children.find((c) => c.path === group.path)
  const landing = group.path && (!landingChild || leaves.includes(landingChild)) ? group.path : leaves[0].path
  if (landing !== route.path) router.push(landing)
}

const crumbs = computed(() => {
  const groupLabel = groupOf(route.path)?.label ?? '门店作业'
  const title = PAGE_TITLE[route.path] ?? '工作台'
  // 一级与页面同名时（工作台 / 待办审批）不重复显示
  return { groupLabel, title, same: groupLabel === title }
})
</script>

<template>
  <div class="app">
    <aside class="rail">
      <div class="rail-brand">
        <div class="brand-leaf">
          <Icon name="i-leaf" />
        </div>
        <div>
          <div class="brand-name">果链智联</div>
          <div class="brand-sub">STORE COUNTER · 门店台</div>
        </div>
      </div>

      <nav class="rail-nav" aria-label="门店台导航">
        <p class="rail-label">STORE OPERATIONS</p>
        <div
          v-for="group in visibleGroups"
          :key="group.id"
          :class="`rail-group ${isGroupOpen(group) ? 'open' : ''} ${isGroupActive(group) ? 'active' : ''}`"
        >
          <div class="rail-parent-row">
            <button type="button" class="rail-item rail-parent" @click="clickGroup(group)">
              <Icon :name="group.icon" />
              <span class="rail-name">{{ group.label }}</span>
            </button>
            <button
              type="button"
              class="rail-caret-btn"
              :aria-expanded="isGroupOpen(group)"
              :aria-label="`${isGroupOpen(group) ? '收起' : '展开'}${group.label}`"
              @click="toggleGroup(group)"
            >
              <Icon name="i-chevron" class="rail-caret" />
            </button>
          </div>
          <div v-if="isGroupOpen(group)" class="rail-children">
            <RouterLink
              v-for="leaf in visibleLeaves(group)"
              :key="leaf.path"
              :to="leaf.path"
              :class="`rail-item rail-sub ${route.path === leaf.path ? 'active' : ''}`"
            >
              <Icon :name="leaf.icon" />
              <span class="rail-name">{{ leaf.label }}</span>
              <span v-if="leaf.path === '/app/pos'" class="rail-badge rail-badge-soft">A01</span>
              <span v-else-if="badgeOf(leaf.path) !== null" class="rail-badge">{{ badgeOf(leaf.path) }}</span>
            </RouterLink>
          </div>
        </div>
      </nav>

      <div class="rail-foot">
        <div class="rail-shift">
          <div>
            <span>SHIFT · A班</span>
            <b>07:00 — 15:00</b>
          </div>
          <button @click="store.openModal({ type: 'shift' })">交班</button>
        </div>
        <div class="user-card">
          <div class="user-avatar">{{ store.employee.initial }}</div>
          <div class="user-meta">
            <b>{{ store.employee.name }}</b>
            <span> {{ store.employee.role }} · 工号 {{ store.employee.code }} </span>
          </div>
          <button class="logout" @click="store.openModal({ type: 'logout' })">退出</button>
        </div>
      </div>
    </aside>

    <div class="shell">
      <header class="topbar">
        <div class="crumbs">
          <b v-if="crumbs.same">{{ crumbs.title }}</b>
          <template v-else>
            <span>{{ crumbs.groupLabel }}</span>
            <span class="sep">/</span>
            <b>{{ crumbs.title }}</b>
          </template>
          <span class="crumb-store">
            <span class="dot" />
            {{ store.storeName }}
          </span>
        </div>
        <div class="top-actions">
          <button :class="`net-toggle ${store.offline ? 'offline' : ''}`" @click="store.toggleOffline()" title="切换离线演示">
            <span class="dot" />
            <span>{{ store.offline ? '离线' : '在线' }}</span>
          </button>
          <div class="clock">
            {{ nowHM(now) }}
            <small>A班 · 07:00–15:00</small>
          </div>
          <button class="shift-chip" @click="store.openModal({ type: 'shift' })">
            <Icon name="i-shift" :style="{ width: 12, height: 12 }" />
            <b>交班日结</b>
          </button>
          <div class="top-user">
            <div class="user-avatar">{{ store.employee.initial }}</div>
            <div>
              <b>{{ store.employee.name }}</b>
              <span>{{ store.employee.role }}</span>
            </div>
          </div>
        </div>
      </header>

      <main class="workspace">
        <div v-if="store.offline" class="offline-banner">
          <div class="ob-left">
            <Icon name="i-warn" />
            离线收银中
            <span>本地已缓存价格与优惠券，联网后自动补传；仅支持现金收款。</span>
          </div>
          <div class="ob-right">待补传 <b>{{ store.queued }}</b> 笔 · 已启用</div>
        </div>

        <Suspense>
          <template #default>
            <RouterView />
          </template>
          <template #fallback>
            <div class="route-loading" role="status" aria-live="polite">
              <span class="route-spinner" aria-hidden="true" />
              <span>正在加载作业台…</span>
            </div>
          </template>
        </Suspense>
      </main>
    </div>

    <ModalHost />
  </div>
</template>