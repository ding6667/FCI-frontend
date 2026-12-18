import { bizRequest } from '../bizClient'

/**
 * 商品域（fci-art）对外只读接口（W1 范例，其余域按同样模式建 stk/oms/crm/store/omp/fin）
 * 返回类型暂用 unknown，由页面/store 经 normalize 适配到既有前端 types。
 * 端点以 art 服务对外 REST 为准（网关 /api/art/** → StripPrefix=2）。
 */

export function listProducts(params?: Record<string, unknown>) {
  return bizRequest<unknown>('art', { method: 'GET', url: '/products', params })
}

export function listSkus(params?: { storeId?: string; categoryId?: string; pageNo?: number; pageSize?: number }) {
  return bizRequest<unknown>('art', { method: 'GET', url: '/skus', params })
}

export function getSku(skuId: string | number) {
  return bizRequest<unknown>('art', { method: 'GET', url: `/skus/${skuId}` })
}

export function calcPrice(params: { skuId: string | number; storeId: string | number; qty?: number; memberId?: string | number }) {
  return bizRequest<unknown>('art', { method: 'GET', url: '/prices/calc', params })
}

export function listEffectivePrice(params: { skuId: string | number; storeId: string | number }) {
  return bizRequest<unknown>('art', { method: 'GET', url: '/prices/effective', params })
}