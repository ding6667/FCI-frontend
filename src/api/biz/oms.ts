import { bizRequest } from '../bizClient'

/** 订单域（fci-oms）对外接口（只读 + 拣货/配送/售后流程；端点以联调为准，网关 /api/oms/**） */
export const listOrders = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/orders', params })
export const getOrder = (no: string) => bizRequest<unknown>('oms', { method: 'GET', url: `/orders/${no}` })
export const submitPick = (no: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/pick-tasks/${no}/submit`, data: body })
export const dispatchDelivery = (no: string) => bizRequest<unknown>('oms', { method: 'POST', url: `/deliveries/${no}:dispatch` })
export const signDelivery = (no: string) => bizRequest<unknown>('oms', { method: 'POST', url: `/deliveries/${no}:sign` })
export const createAfterSale = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/after-sales', data: body })
export const assessAfterSale = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/after-sales/${id}:assess`, data: body })
export const compensateAfterSale = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/after-sales/${id}:compensate`, data: body })