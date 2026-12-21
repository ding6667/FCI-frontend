import { bizRequest } from '../bizClient'

/** 会员域（fci-crm）对外接口（只读 + 注册/发券/验券；端点以联调为准，网关 /api/crm/**） */
export const listMembers = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/members', params })
export const memberAsset = (id: string) => bizRequest<unknown>('crm', { method: 'GET', url: `/members/${id}:asset` })
/** 对外仅 /members/by-phone（返回 MemberVO）；按手机号快照仅内部 /inner/crm 提供 */
export const memberSnapshotByPhone = (phone: string) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/members/by-phone', params: { phone } })
export const registerMember = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/members', data: body })
/** 发券：后端为 POST /coupons/{id}/issue（模板 ID 走路径） */
export const issueCoupon = (couponId: string, body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/coupons/${couponId}/issue`, data: body })
/** 券模板分页（发券前按名称匹配可用模板） */
export const listCouponTemplates = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/coupons', params })
export const listUsableCoupons = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/coupons:usable', params })
/** 积分变动：POST /members/{id}/points（PointsChangeCmd，幂等 source+changeType+refNo） */
export const changeMemberPoints = (id: string | number, body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/members/${id}/points`, data: body })
export const verifyCoupon = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/coupons/verify', data: body })
/* ---------------- 券模板管理（T7 管理端） ---------------- */
/** 新建/更新券模板：POST /coupons（CouponTemplateCmd） */
export const createCouponTemplate = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/coupons', data: body })
/** 停发券模板：POST /coupons/{id}/stop */
export const stopCouponTemplate = (id: string | number) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/coupons/${id}/stop` })

/* ---------------- 会员储值余额（T10） ---------------- */
/** 余额查询：GET /members/{id}/balance */
export const memberBalance = (id: string | number) =>
  bizRequest<unknown>('crm', { method: 'GET', url: `/members/${id}/balance` })
/** 储值充值：POST /members/{id}/balance/recharge（RechargeCmd：amount/giftAmount/refNo/remark） */
export const rechargeBalance = (id: string | number, body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: `/members/${id}/balance/recharge`, data: body })
/** 储值流水：GET /members/{id}/balance/records（current/size/changeType） */
export const balanceRecords = (id: string | number, params?: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'GET', url: `/members/${id}/balance/records`, params })
