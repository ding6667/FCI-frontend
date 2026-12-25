import { defineAsyncComponent } from 'vue'
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import StoreLayout from '@/layouts/StoreLayout.vue'
import LoginPage from '@/pages/LoginPage.vue'
import { useAppStore } from '@/store/useAppStore'

/**
 * 业务页按路由懒加载：
 * 登录页首屏必须同步加载（否则白屏绕一圈），其余页面拆成独立 chunk，
 * 首屏只加载当前页，避免把 ant-design-vue 全量算进首包。
 */
const DashboardPage = defineAsyncComponent(() => import('@/pages/DashboardPage.vue'))
const PosPage = defineAsyncComponent(() => import('@/pages/PosPage.vue'))
const ExpiryPage = defineAsyncComponent(() => import('@/pages/ExpiryPage.vue'))
const OrdersPage = defineAsyncComponent(() => import('@/pages/OrdersPage.vue'))
const InventoryPage = defineAsyncComponent(() => import('@/pages/InventoryPage.vue'))
const MembersPage = defineAsyncComponent(() => import('@/pages/MembersPage.vue'))
const StocktakePage = defineAsyncComponent(() => import('@/pages/StocktakePage.vue'))
const TransferPage = defineAsyncComponent(() => import('@/pages/TransferPage.vue'))
const ReceivingPage = defineAsyncComponent(() => import('@/pages/ReceivingPage.vue'))
const AfterSalesPage = defineAsyncComponent(() => import('@/pages/AfterSalesPage.vue'))
const PickupPage = defineAsyncComponent(() => import('@/pages/PickupPage.vue'))
const LedgerPage = defineAsyncComponent(() => import('@/pages/LedgerPage.vue'))
const WasteRecordPage = defineAsyncComponent(() => import('@/pages/WasteRecordPage.vue'))
const DeliveryPage = defineAsyncComponent(() => import('@/pages/DeliveryPage.vue'))
const PickTaskPage = defineAsyncComponent(() => import('@/pages/PickTaskPage.vue'))
const StoreProfilePage = defineAsyncComponent(() => import('@/pages/StoreProfilePage.vue'))
const StoreShiftPage = defineAsyncComponent(() => import('@/pages/StoreShiftPage.vue'))
const StoreSettlementPage = defineAsyncComponent(() => import('@/pages/StoreSettlementPage.vue'))

/* 经营管理（商品/营销/采购/BI）管理页，按权限点显隐入口，独立分包 */
const ProductManagePage = defineAsyncComponent(() => import('@/pages/manage/ProductManagePage.vue'))
const MarketingManagePage = defineAsyncComponent(() => import('@/pages/manage/MarketingManagePage.vue'))
const PurchaseManagePage = defineAsyncComponent(() => import('@/pages/manage/PurchaseManagePage.vue'))
const BiDashboardPage = defineAsyncComponent(() => import('@/pages/manage/BiDashboardPage.vue'))
const ShelfPositionPage = defineAsyncComponent(() => import('@/pages/manage/ShelfPositionPage.vue'))
const OmpPlatformPage = defineAsyncComponent(() => import('@/pages/manage/OmpPlatformPage.vue'))
const OmpChannelAllocPage = defineAsyncComponent(() => import('@/pages/manage/OmpChannelAllocPage.vue'))
const OmpReviewPage = defineAsyncComponent(() => import('@/pages/manage/OmpReviewPage.vue'))
const FinCostPage = defineAsyncComponent(() => import('@/pages/manage/FinCostPage.vue'))
const FinInvoicePage = defineAsyncComponent(() => import('@/pages/manage/FinInvoicePage.vue'))
const FinPaymentPage = defineAsyncComponent(() => import('@/pages/manage/FinPaymentPage.vue'))
const FinReconPage = defineAsyncComponent(() => import('@/pages/manage/FinReconPage.vue'))
const ExtToolsPage = defineAsyncComponent(() => import('@/pages/ExtToolsPage.vue'))

/* 管理台（SYS 员工域）同样按页分包，只有拥有对应权限点的员工才会加载 */
const EmployeesPage = defineAsyncComponent(() => import('@/pages/admin/EmployeesPage.vue'))
const RolesPage = defineAsyncComponent(() => import('@/pages/admin/RolesPage.vue'))
const PermissionsPage = defineAsyncComponent(() => import('@/pages/admin/PermissionsPage.vue'))
const ApprovalsPage = defineAsyncComponent(() => import('@/pages/admin/ApprovalsPage.vue'))
const LogsPage = defineAsyncComponent(() => import('@/pages/admin/LogsPage.vue'))

/* 二期人事（HR 域）六个页面，按权限点显隐入口，同样懒加载分包 */
const ShiftsPage = defineAsyncComponent(() => import('@/pages/hr/ShiftsPage.vue'))
const SchedulesPage = defineAsyncComponent(() => import('@/pages/hr/SchedulesPage.vue'))
const AttendancePage = defineAsyncComponent(() => import('@/pages/hr/AttendancePage.vue'))
const LeavesPage = defineAsyncComponent(() => import('@/pages/hr/LeavesPage.vue'))
const CertificatesPage = defineAsyncComponent(() => import('@/pages/hr/CertificatesPage.vue'))
const ProfilePage = defineAsyncComponent(() => import('@/pages/hr/ProfilePage.vue'))

const routes: RouteRecordRaw[] = [
  { path: '/login', component: LoginPage },
  {
    path: '/app',
    component: StoreLayout,
    children: [
      { path: '', redirect: '/app/dashboard' },
      { path: 'dashboard', component: DashboardPage },
      { path: 'pos', component: PosPage },
      { path: 'expiry', component: ExpiryPage },
      { path: 'orders', component: OrdersPage },
      { path: 'inventory', component: InventoryPage },
      { path: 'inventory-batches', component: InventoryPage },
      { path: 'stocktake', component: StocktakePage },
      { path: 'transfer', component: TransferPage },
      { path: 'receiving', component: ReceivingPage },
      { path: 'after-sales', component: AfterSalesPage },
      { path: 'reservations', component: PickupPage },
      { path: 'ledger', component: LedgerPage },
      { path: 'waste-records', component: WasteRecordPage },
      { path: 'deliveries', component: DeliveryPage },
      { path: 'pick-tasks', component: PickTaskPage },
      { path: 'store/profile', component: StoreProfilePage },
      { path: 'store/shifts', component: StoreShiftPage },
      { path: 'store/settlements', component: StoreSettlementPage },
      { path: 'members', component: MembersPage },
      { path: 'manage/products', component: ProductManagePage },
      { path: 'manage/marketing', component: MarketingManagePage },
      { path: 'manage/purchase', component: PurchaseManagePage },
      { path: 'manage/bi', component: BiDashboardPage },
      { path: 'manage/shelf-positions', component: ShelfPositionPage },
      { path: 'omp/platforms', component: OmpPlatformPage },
      { path: 'omp/channel-allocs', component: OmpChannelAllocPage },
      { path: 'omp/reviews', component: OmpReviewPage },
      { path: 'fin/cost', component: FinCostPage },
      { path: 'fin/invoices', component: FinInvoicePage },
      { path: 'fin/payments', component: FinPaymentPage },
      { path: 'fin/recon', component: FinReconPage },
      { path: 'ext-tools', component: ExtToolsPage },
      { path: 'admin/approvals', component: ApprovalsPage },
      { path: 'admin/employees', component: EmployeesPage },
      { path: 'admin/roles', component: RolesPage },
      { path: 'admin/permissions', component: PermissionsPage },
      { path: 'admin/logs', component: LogsPage },
      { path: 'hr/shifts', component: ShiftsPage },
      { path: 'hr/schedules', component: SchedulesPage },
      { path: 'hr/attendance', component: AttendancePage },
      { path: 'hr/leaves', component: LeavesPage },
      { path: 'hr/certificates', component: CertificatesPage },
      { path: 'hr/profile', component: ProfilePage },
    ],
  },
  { path: '/', redirect: '/app/dashboard' },
  { path: '/:pathMatch(.*)*', redirect: '/app/dashboard' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 未登录访问门店台：跳回登录页（对应原 RequireAuth）
router.beforeEach((to) => {
  if (to.path.startsWith('/app') && !useAppStore().loggedIn) {
    return { path: '/login', replace: true }
  }
  return true
})

export default router