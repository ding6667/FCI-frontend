import { bizRequest } from '../bizClient'

/** 门店域（fci-store）对外接口（网关 /api/store/**，StripPrefix=2） */

/* ───────────── 门店档案 StoreAdminController ───────────── */
export const listStores = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/stores', params })
export const getStore = (id: string) => bizRequest<unknown>('store', { method: 'GET', url: `/stores/${id}` })
export const createStore = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/stores', data: body })
export const updateStore = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'PUT', url: `/stores/${id}`, data: body })
export const deleteStore = (id: string) =>
  bizRequest<unknown>('store', { method: 'DELETE', url: `/stores/${id}` })
export const nearbyStores = (params: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/stores:nearby', params })

/* ───────────── 交接班 ShiftHandoverController ───────────── */
export const listShiftHandovers = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/shift-handovers', params })
export const getShiftHandover = (id: string) =>
  bizRequest<unknown>('store', { method: 'GET', url: `/shift-handovers/${id}` })
export const createShiftHandover = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/shift-handovers', data: body })
export const confirmShiftHandover = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'PUT', url: `/shift-handovers/${id}/confirm`, data: body })

/* ───────────── 收银班次 / 收银员排班 CounterShiftController ───────────── */
export const listCounterShifts = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/counter-shifts', params })
export const createCounterShift = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/counter-shifts', data: body })
export const updateCounterShift = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'PUT', url: `/counter-shifts/${id}`, data: body })
export const listCashierShifts = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/cashier-shifts', params })
export const openCashierShift = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/cashier-shifts', data: body })
export const closeCashierShift = (id: string, body?: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'PUT', url: `/cashier-shifts/${id}/close`, data: body })

/* ───────────── 日结 DailySettlementController ───────────── */
export const listDailySettlements = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/daily-settlements', params })
export const submitDailySettlement = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/daily-settlements', data: body })
export const reviewDailySettlement = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'PUT', url: `/daily-settlements/${id}/review`, data: body })

/* ───────────── 日结核对 / 长短款 / 称重 SettlementController ───────────── */
/** 日结与长短款分级：后端为 @RequestParam storeId + bizDate（非 body） */
export const dailySettle = (params: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/settlements:daily', params })
export const handleSettleDiff = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: `/settlements/${id}:handle-diff`, data: body })
export const recordWeighing = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/weighings', data: body })
export const manualReweigh = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: `/weighings/${id}:manual-reweigh`, data: body })

/* ───────────── 称重记录 WeighingRecordController ───────────── */
export const listWeighingRecords = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/weighing-records', params })

/* ───────────── 排班与交接动作 ShiftController ───────────── */
export const currentCashier = (params: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/shifts:current-cashier', params })
export const scheduleShift = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/shifts:schedule', data: body })
export const handoverShift = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/shifts:handover', data: body })

/* ---------------- 扩展：离线收银 / 退换货代理 / 排班校验 / 小票 ---------------- */
export const createOfflineTrade = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/offline-trades', data: body })
export const syncOfflineTrades = () =>
  bizRequest<unknown>('store', { method: 'POST', url: '/offline-trades:sync' })
export const listOfflineTrades = (storeId?: string | number) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/offline-trades', params: { storeId } })
export const proxyAfterSale = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/after-sales:proxy', data: body })
export const checkScheduleConflict = (employeeId: string | number, workDate: string) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/shifts:schedule-check', params: { employeeId, workDate } })
export const printReceipt = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/receipts:print', data: body })
