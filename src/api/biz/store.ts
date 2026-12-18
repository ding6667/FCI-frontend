import { bizRequest } from '../bizClient'

/** 门店域（fci-store）对外接口（门店/称重/交接/日结；端点以联调为准，网关 /api/store/**） */
export const getStore = (id: string) => bizRequest<unknown>('store', { method: 'GET', url: `/stores/${id}` })
export const nearbyStores = (params: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/stores:nearby', params })
export const recordWeighing = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/weighings', data: body })
export const manualReweigh = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: `/weighings/${id}:manual-reweigh`, data: body })
export const dailySettle = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/settlements:daily', data: body })
export const handleSettleDiff = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: `/settlements/${id}:handle-diff`, data: body })
export const currentCashier = (params: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'GET', url: '/shifts:current-cashier', params })
export const scheduleShift = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/shifts:schedule', data: body })
export const handoverShift = (body: Record<string, unknown>) =>
  bizRequest<unknown>('store', { method: 'POST', url: '/shifts:handover', data: body })