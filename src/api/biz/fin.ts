import { bizRequest } from '../bizClient'

/** 账务域（fci-fin）对外接口（支付/退款/对账/BI；端点以联调为准，网关 /api/fin/**） */
export const createPayment = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/payments', data: body })
export const paymentCallback = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/payments/callback', data: body })
/** 退款：后端为 POST /payments/refund（RefundCmd 内含支付流水号），非路径变量 */
export const refundPayment = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/payments/refund', data: body })
export const importRecon = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/reconciliations/import', data: body })
export const autoMatchRecon = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/reconciliations/auto-match', params })
export const creditUsed = (params: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/reconciliations/credit-used', params })
export const queryMetric = (metricCode: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: `/reports/metrics/${metricCode}`, params })
export const drillMetric = (metricCode: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: `/reports/metrics/${metricCode}:drill`, params })
/* ---------------- BI 看板与对账（T7 管理端） ---------------- */
export const biDashboard = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/bi/dashboard', params })
/** 启用指标列表：GET /bi/metrics/active */
export const activeMetrics = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/bi/metrics/active', params })
/** 对账明细分页：GET /reconciliations?current&size */
export const reconPage = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/reconciliations', params })
