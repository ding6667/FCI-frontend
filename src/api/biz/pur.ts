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