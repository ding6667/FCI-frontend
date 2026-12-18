import { bizRequest } from '../bizClient'

/** 账务域（fci-fin）对外接口（支付/退款/对账/BI；端点以联调为准，网关 /api/fin/**） */
export const createPayment = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/payments', data: body })
export const paymentCallback = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/payments:callback', data: body })
export const refundPayment = (payNo: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/payments/${payNo}:refund`, data: body })
export const importRecon = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/reconciliations:import', data: body })
export const autoMatchRecon = () => bizRequest<unknown>('fin', { method: 'POST', url: '/reconciliations:auto-match' })
export const creditUsed = (params: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/reconciliations:credit-limit', params })
export const queryMetric = (metricCode: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: `/reports/metrics/${metricCode}`, params })
export const drillMetric = (metricCode: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: `/reports/metrics/${metricCode}:drill`, params })