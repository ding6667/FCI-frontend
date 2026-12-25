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
/* ---------------- SKU 成本（CostController /sku-costs） ---------------- */
/** 成本变动分页：GET /sku-costs?current&size&skuId&storeId&costType */
export const skuCostPage = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/sku-costs', params })
/** 成本登记/调价：POST /sku-costs（SkuCostCmd） */
export const createSkuCost = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/sku-costs', data: body })
/** SKU 最新成本：GET /sku-costs/latest?skuId&storeId */
export const latestSkuCost = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/sku-costs/latest', params })

/* ---------------- 发票（InvoiceController /invoices） ---------------- */
/** 发票分页：GET /invoices?current&size&orderId&memberId&issueStatus */
export const invoicePage = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/invoices', params })
/** 发票详情：GET /invoices/{id} */
export const invoiceDetail = (id: number | string) =>
  bizRequest<unknown>('fin', { method: 'GET', url: `/invoices/${id}` })
/** 开票申请：POST /invoices（InvoiceApplyCmd） */
export const applyInvoice = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/invoices', data: body })
/** 开票结果回填：POST /invoices/{id}/issue（InvoiceIssueCmd） */
export const issueInvoice = (id: number | string, body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/invoices/${id}/issue`, data: body })
/** 红冲：POST /invoices/{id}/red-flush（InvoiceRedCmd） */
export const redFlushInvoice = (id: number | string, body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/invoices/${id}/red-flush`, data: body })
/** 作废：POST /invoices/{id}/void */
export const voidInvoice = (id: number | string) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/invoices/${id}/void` })

/* ---------------- 支付/收款（PaymentController /payments，只读） ---------------- */
/** 按订单查支付与退款流水：GET /payments?orderId（返回 List<PaymentVO>） */
export const paymentsByOrder = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/payments', params })
/** 按支付流水号查询：GET /payments/{payNo} */
export const paymentByPayNo = (payNo: string) =>
  bizRequest<unknown>('fin', { method: 'GET', url: `/payments/${payNo}` })
/** 日结实收合计：GET /payments/received?storeId&bizDate&channel（返回 BigDecimal） */
export const paymentsReceived = (params: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/payments/received', params })

/* ---------------- 渠道对账补充操作（ReconciliationController） ---------------- */
/** 单笔匹配：POST /reconciliations/{id}/match */
export const matchRecon = (id: number | string) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/reconciliations/${id}/match` })
/** 差异处置：POST /reconciliations/{id}/mark-diff（MarkDiffCmd） */
export const markDiffRecon = (id: number | string, body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/reconciliations/${id}/mark-diff`, data: body })


/* ---------------- 扩展：报表导出 / 发票 mock / 支付 mock / 成本审批 ---------------- */
export function exportReportCsv(params: { from?: string; to?: string; storeId?: string | number }) {
  const token = sessionStorage.getItem('fci:access_token') || localStorage.getItem('fci:access_token') || ''
  const query = new URLSearchParams()
  if (params.from) query.set('from', params.from)
  if (params.to) query.set('to', params.to)
  if (params.storeId) query.set('storeId', String(params.storeId))
  return fetch(`/api/fin/reports/export?${query.toString()}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  }).then(async (res) => {
    if (!res.ok) throw new Error(`导出失败：${res.status}`)
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `report_${params.from || 'all'}_${params.to || 'now'}.csv`
    a.click()
    URL.revokeObjectURL(url)
  })
}
export const mockIssueInvoice = (id: string | number) =>
  bizRequest<unknown>('fin', { method: 'POST', url: `/invoices/${id}:mock-issue` })
export const mockPrepay = (body: Record<string, unknown>) =>
  bizRequest<unknown>('fin', { method: 'POST', url: '/payments:mock-prepay', data: body })
export const costApprovalCheck = (params: { skuId: string | number; newCost: number; storeId?: string | number }) =>
  bizRequest<unknown>('fin', { method: 'GET', url: '/sku-costs:approval-check', params })
