import { bizRequest } from '../bizClient'

/** 采购域（fci-pur）对外接口（网关 /api/pur/**，StripPrefix=2） */

/* 采购订单 */
export const listPurchaseOrders = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/purchase-orders', params })
export const createPurchaseOrder = (body: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'POST', url: '/purchase-orders', data: body })
export const releasePurchaseOrder = (poNo: string) =>
  bizRequest<unknown>('pur', { method: 'POST', url: `/purchase-orders/${poNo}/release` })
/** 补货建议：GET /purchase-orders/replenish-suggestions?storeId（后端当前返回 List<String>，可能为空） */
export const replenishSuggestions = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/purchase-orders/replenish-suggestions', params })

/* 供应商 */
export const listSuppliers = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/suppliers', params })
export const saveSupplier = (body: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'POST', url: '/suppliers', data: body })

/* 到货验收 */
export const listGoodsReceipts = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/goods-receipts', params })
export const receiveGoods = (body: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'POST', url: '/goods-receipts/receive', data: body })

/* ---------------- 扩展：供应商评分 / 补货因子 / 预约窗口 ---------------- */
export const listSupplierScores = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/supplier-scores', params })
export const refreshSupplierScores = (period?: string) =>
  bizRequest<unknown>('pur', { method: 'POST', url: '/supplier-scores:refresh', params: { period } })
export const replenishSuggestionsExt = (storeId?: string | number) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/replenish-suggestions/ext', params: { storeId } })
export const deliveryWindowCheck = (params: { storeId: string | number; arriveDate: string; timeWindow: string }) =>
  bizRequest<unknown>('pur', { method: 'GET', url: '/delivery-appointments:window-check', params })
