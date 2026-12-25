import { bizRequest } from '../bizClient'

/** 订单域（fci-oms）对外接口（只读 + 拣货/配送/售后流程；端点以联调为准，网关 /api/oms/**） */
export const listOrders = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/orders', params })
/** 建单：POST /orders（OrderCreateCmd），返回订单号 orderNo */
export const createOrder = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/orders', data: body })
export const getOrder = (no: string) => bizRequest<unknown>('oms', { method: 'GET', url: `/orders/${no}` })
/** 自提核销：POST /orders/{no}/pickup-verify?pickupCode=（5-待自提→6-已完成） */
export const pickupVerify = (no: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/orders/${no}/pickup-verify`, params })
/** 订单拣货任务列表：GET /pick-tasks/order/{orderId} */
export const listPickTasksByOrder = (orderId: string | number) =>
  bizRequest<unknown>('oms', { method: 'GET', url: `/pick-tasks/order/${orderId}` })
/** 开始拣货：POST /pick-tasks/{taskNo}/start?pickerEmpId= */
export const startPickTask = (taskNo: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/pick-tasks/${taskNo}/start`, params })
/** 骑手取货：POST /deliveries/{deliveryNo}/pickup（1-已派单→3-配送中） */
export const pickupDelivery = (deliveryNo: string) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/deliveries/${deliveryNo}/pickup` })
export const submitPick = (no: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/pick-tasks/${no}/submit`, data: body })
/** 配送单分页：GET /deliveries?storeId&status */
export const listDeliveries = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/deliveries', params })
/** 派单：POST /deliveries/{deliveryNo}/dispatch，需 DeliveryDispatchCmd */
export const dispatchDelivery = (no: string, body: Record<string, unknown> = {}) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/deliveries/${no}/dispatch`, data: body })
/** 送达签收：POST /deliveries/{deliveryNo}/arrive?signStatus=…&abnormalReason=… */
export const signDelivery = (no: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/deliveries/${no}/arrive`, params })
export const createAfterSale = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/after-sales', data: body })
/** 售后工单分页：GET /after-sales?storeId&status */
export const listAfterSales = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/after-sales', params })
/** 售后工单详情：GET /after-sales/{ticketNo} */
export const getAfterSale = (ticketNo: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: `/after-sales/${ticketNo}` })
export const assessAfterSale = (id: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/after-sales/${id}/assess`, data: body })
/** 发起退款：POST /refunds（RefundApplyCmd：ticketId/refundAmount/refundChannel） */
export const applyRefund = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/refunds', data: body })
/** 赔付：后端为独立资源 POST /compensations（CompensationCreateCmd），非 after-sales 子路径 */
export const compensateAfterSale = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/compensations', data: body })
/* ---------------- 配送履约（DeliveryController） ---------------- */
/** 创建配送单：POST /deliveries（DeliveryCreateCmd：orderId 必填，仅配送中订单可建） */
export const createDelivery = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/deliveries', data: body })
/** 配送单详情：GET /deliveries/{deliveryNo} */
export const getDelivery = (deliveryNo: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: `/deliveries/${deliveryNo}` })
/** 取消配送单：POST /deliveries/{deliveryNo}/cancel?reason=（已完成/已取消不可取消） */
export const cancelDelivery = (deliveryNo: string, params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/deliveries/${deliveryNo}/cancel`, params })

/* ---------------- 拣货任务（PickTaskController） ---------------- */
/** 拣货任务分页：GET /pick-tasks?storeId&status&page&size */
export const listPickTasks = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/pick-tasks', params })
/** 拣货任务详情：GET /pick-tasks/{taskNo} */
export const getPickTask = (taskNo: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: `/pick-tasks/${taskNo}` })

/** 缺货上报：POST /pick-tasks/{taskNo}/shortage（ShortageReportCmd，lines 非空） */
export const reportPickShortage = (taskNo: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/pick-tasks/${taskNo}/shortage`, data: body })
/** 顾客确认补差：POST /pick-tasks/{taskNo}/confirm-diff（2-待顾客确认→3-已复核） */
export const confirmPickDiff = (taskNo: string) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/pick-tasks/${taskNo}/confirm-diff` })
/** 缺货等价替换：POST /pick-tasks/{taskNo}/shortage/substitute（ShortageSubstituteCmd，lines 非空） */
export const substitutePickShortage = (taskNo: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/pick-tasks/${taskNo}/shortage/substitute`, data: body })
/** 缺货替换记录：GET /pick-tasks/{taskNo}/substitutes */
export const listPickSubstitutes = (taskNo: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: `/pick-tasks/${taskNo}/substitutes` })

/* ---------------- 扩展：退货复检 / 责任判定 / 履约路由 / 评价聚合 ---------------- */
export const listReturnReceipts = (ticketNo?: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/return-receipts', params: { ticketNo } })
export const createReturnReceipt = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/return-receipts', data: body })
export const inspectReturnReceipt = (id: string | number, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/return-receipts/${id}:inspect`, data: body })
export const decideLiability = (ticketNo: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: `/after-sales/${ticketNo}:liability`, data: body })
export const listFulfillmentPolicies = () =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/fulfillment-policies' })
export const saveFulfillmentPolicy = (body: Record<string, unknown>) =>
  bizRequest<unknown>('oms', { method: 'POST', url: '/fulfillment-policies', data: body })
export const routeOrder = (orderNo: string) =>
  bizRequest<unknown>('oms', { method: 'GET', url: `/orders/${orderNo}:route` })
export const orderReviewStats = (storeId?: string | number) =>
  bizRequest<unknown>('oms', { method: 'GET', url: '/reviews/stats', params: { storeId } })
