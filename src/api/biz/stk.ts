import { bizRequest } from '../bizClient'

/** 库存域（fci-stk）对外接口（只读 + 调拨/报损流程；端点以联调为准，网关 /api/stk/**） */
export const listInventory = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/inventory', params })
export const listBatches = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/batches', params })
export const nearExpiryBatches = () => bizRequest<unknown>('stk', { method: 'GET', url: '/batches:near-expiry' })
export const listStocktakes = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/stocktakes', params })
export const listWasteRecords = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'GET', url: '/waste-records', params })
export const recordWaste = (body: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/waste-records', data: body })
export const createTransfer = (body: Record<string, unknown>) =>
  bizRequest<unknown>('stk', { method: 'POST', url: '/transfers', data: body })
export const shipTransfer = (no: string) => bizRequest<unknown>('stk', { method: 'POST', url: `/transfers/${no}:ship` })
export const receiveTransfer = (no: string) => bizRequest<unknown>('stk', { method: 'POST', url: `/transfers/${no}:receive` })