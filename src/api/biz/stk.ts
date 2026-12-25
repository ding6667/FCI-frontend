import { bizRequest } from '../bizClient'

/** 库存域（fci-stk）对外接口（只读 + 调拨/报损流程；端点以联调为准，网关 /api/stk/**） */
export const listInventory = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/inventories', params })
export const listBatches = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/batches', params })
export const nearExpiryBatches = () =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/contract/batches/near-expiry' })
export const listStocktakes = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/stocktakes', params })
export const listWasteRecords = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/waste-records', params })
export const recordWaste = (body: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/waste-records', data: body })
/** 批次停售：POST /contract/batches/{batchNo}/stop-sale?reason= */
export const stopSale = (batchNo: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: `/contract/batches/${batchNo}/stop-sale`, params })
/** 锁定库存：POST /contract/inventory/lock?skuId=&storeId=&quantity=&orderId=&orderNo=（下单时 oms 内部已锁，可显式复核） */
export const lockInventory = (params: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/contract/inventory/lock', params })
/** 扣减库存：POST /contract/inventory/deduct?orderId=&orderNo=（支付成功后把锁定量结转已扣减） */
export const deductInventory = (params: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/contract/inventory/deduct', params })
/** 调拨走 /contract/transfers（StockContractController：apply→ship→receive 用同一 transferNo） */
export const createTransfer = (body: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/contract/transfers', data: body })
export const shipTransfer = (no: string) =>
  bizRequest<unknown>('stk', { method: 'POST', url: `/contract/transfers/${no}/ship` })
export const receiveTransfer = (no: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: `/contract/transfers/${no}/receive`, params })
/** 报损记录详情：GET /waste-records/{id} */
export const getWasteRecord = (id: string | number) =>
  bizRequest<unknown>('stk', { method: 'GET', url: `/waste-records/${id}` })

/* ---------------- 扩展：盘点确认调账 / 转制果切 ---------------- */
export const confirmStocktake = (id: string | number) =>
  bizRequest<unknown>('stk', { method: 'POST', url: `/stocktakes/${id}:confirm` })
export const adjustStocktake = (id: string | number) =>
  bizRequest<unknown>('stk', { method: 'POST', url: `/stocktakes/${id}:adjust` })
export const reprocessWaste = (body: { recipeId: number; batchId: number; portions: number; operatorEmpId?: number }) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/waste-records:reprocess', data: body })
