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
/** 临期阶梯折价：POST /prices/near-expiry-discount（NearExpiryDiscountCmd：batchId/rate/approvalId） */
export function applyNearExpiryDiscount(body: { batchId: number; rate: number; approvalId: number }) {
  return bizRequest<unknown>('art', { method: 'POST', url: '/prices/near-expiry-discount', data: body })
}
/* ---------------- 商品管理（T7 管理端） ---------------- */
export const saveProduct = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/products', data: body })
export const onShelfProduct = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'POST', url: `/products/${id}/on-shelf` })
export const offShelfProduct = (id: string | number, reason = '') =>
  bizRequest<unknown>('art', { method: 'POST', url: `/products/${id}/off-shelf`, params: { reason } })

/* 分类 */
export const listCategories = (parentId: string | number = 0) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/categories', params: { parentId } })
export const saveCategory = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/categories', data: body })

/* SKU */
export const listSkusByProduct = (productId: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/skus', params: { productId } })
export const saveSku = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/skus', data: body })
export const onShelfSku = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'POST', url: `/skus/${id}/on-shelf` })
export const offShelfSku = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'POST', url: `/skus/${id}/off-shelf` })

/* 价格方案 */
export const listPricePlans = (skuId: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/price-plans', params: { skuId } })
export const savePricePlan = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/price-plans', data: body })

/* 分级标准（内部接口 /inner/art/grade-standards） */
export const listGradeStandards = (categoryId: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/inner/art/grade-standards', params: { categoryId } })

/* 促销活动 */
export const listPromotions = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/promotions', params })
export const savePromotion = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/promotions', data: body })
export const stopPromotion = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'POST', url: `/promotions/${id}/stop` })
/* 陈列位（BR-11） */
export const listShelfPositions = (storeId: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/shelf-positions', params: { storeId } })
export const getShelfPosition = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: `/shelf-positions/${id}` })
export const saveShelfPosition = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/shelf-positions', data: body })
export const bindShelfPosition = (id: string | number, skuId: string | number) =>
  bizRequest<unknown>('art', { method: 'POST', url: `/shelf-positions/${id}/bind`, params: { skuId } })
export const unbindShelfPosition = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'POST', url: `/shelf-positions/${id}/unbind` })
export const disableShelfPosition = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'POST', url: `/shelf-positions/${id}/disable` })


/* ---------------- 扩展：分级标准 / 商品图册 ---------------- */
export const listGradeStandardAdmin = (categoryId?: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/grade-standards', params: { categoryId } })
export const saveGradeStandard = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/grade-standards', data: body })
export const deleteGradeStandard = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'DELETE', url: `/grade-standards/${id}` })
export const listProductImages = (productId: string | number) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/product-images', params: { productId } })
export const saveProductImage = (body: Record<string, unknown>) =>
  bizRequest<unknown>('art', { method: 'POST', url: '/product-images', data: body })
export const deleteProductImage = (id: string | number) =>
  bizRequest<unknown>('art', { method: 'DELETE', url: `/product-images/${id}` })

/* 会员价计算（读取 CRM 等级折扣率） */
export const calcMemberPrice = (params: { skuId: string | number; memberId: string | number; qty?: number }) =>
  bizRequest<unknown>('art', { method: 'GET', url: '/prices/member-calc', params })
