import { bizRequest } from '../bizClient'

/** 线上运营域（fci-omp）对外接口（目录/渠道可售/平台映射；端点以联调为准，网关 /api/omp/**） */
export const getCatalog = (params: { storeId: string; categoryId?: string; pageNo?: number; pageSize?: number }) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/catalog', params })
export const publishChannel = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/channels/publish', data: body })
export const resolvePlatformOrder = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/platform-orders:resolve', data: body })
export const checkDeliveryArea = (params: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/delivery-areas:check', params })