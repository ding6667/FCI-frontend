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
/* ------------------------------ 平台档案 /platforms ------------------------------ */
/** 分页查询：current/size + keyword(编码或名称模糊) + status(0停用/1启用) */
export const listPlatforms = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/platforms', params })
export const getPlatform = (id: number | string) =>
  bizRequest<unknown>('omp', { method: 'GET', url: `/platforms/${id}` })
export const createPlatform = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/platforms', data: body })
export const updatePlatform = (id: number | string, body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'PUT', url: `/platforms/${id}`, data: body })
export const deletePlatform = (id: number | string) =>
  bizRequest<unknown>('omp', { method: 'DELETE', url: `/platforms/${id}` })
/** 维护同步状态：PATCH /platforms/{id}/sync-status?syncStatus=&lastSyncTime=yyyy-MM-dd HH:mm:ss */
export const updatePlatformSyncStatus = (
  id: number | string,
  params: { syncStatus: number; lastSyncTime?: string },
) => bizRequest<unknown>('omp', { method: 'PATCH', url: `/platforms/${id}/sync-status`, params })

/* ------------------------------ 渠道可售量分配 /channel-allocs ------------------------------ */
/** 分页查询：current/size + skuId/storeId/channel/syncStatus */
export const listChannelAllocs = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/channel-allocs', params })
export const getChannelAlloc = (id: number | string) =>
  bizRequest<unknown>('omp', { method: 'GET', url: `/channel-allocs/${id}` })
export const createChannelAlloc = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/channel-allocs', data: body })
export const updateChannelAlloc = (id: number | string, body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'PUT', url: `/channel-allocs/${id}`, data: body })
export const deleteChannelAlloc = (id: number | string) =>
  bizRequest<unknown>('omp', { method: 'DELETE', url: `/channel-allocs/${id}` })
/** 记录渠道同步结果：POST /channel-allocs/{id}/sync?syncStatus=&failReason=（0待同步/1已同步/2同步失败） */
export const syncChannelAlloc = (
  id: number | string,
  params: { syncStatus: number; failReason?: string },
) => bizRequest<unknown>('omp', { method: 'POST', url: `/channel-allocs/${id}/sync`, params })

/* ------------------------------ 购买评价 /reviews ------------------------------ */
/** 分页查询：current/size + skuId/storeId/memberId/orderId/visibleFlag */
export const listReviews = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/reviews', params })
export const getReview = (id: number | string) =>
  bizRequest<unknown>('omp', { method: 'GET', url: `/reviews/${id}` })
/** 门店回复：POST /reviews/{id}/reply，body { replyContent } */
export const replyReview = (id: number | string, body: { replyContent: string }) =>
  bizRequest<unknown>('omp', { method: 'POST', url: `/reviews/${id}/reply`, data: body })
export const deleteReview = (id: number | string) =>
  bizRequest<unknown>('omp', { method: 'DELETE', url: `/reviews/${id}` })

/* ---------------- 扩展：购物车 / 投放位 / 平台拉单 ---------------- */
export const getCart = (memberId: string | number, storeId: string | number) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/cart', params: { memberId, storeId } })
export const addCartItem = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/cart/items', data: body })
export const updateCartItem = (id: string | number, qty: number) =>
  bizRequest<unknown>('omp', { method: 'PUT', url: `/cart/items/${id}`, data: { qty } })
export const deleteCartItem = (id: string | number) =>
  bizRequest<unknown>('omp', { method: 'DELETE', url: `/cart/items/${id}` })
export const listCampaignSlots = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'GET', url: '/campaign-slots', params })
export const saveCampaignSlot = (body: Record<string, unknown>) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/campaign-slots', data: body })
export const mockPlatformPull = (platformId?: string | number) =>
  bizRequest<unknown>('omp', { method: 'POST', url: '/platform-orders:mock-pull', params: { platformId } })
