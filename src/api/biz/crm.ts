import { bizRequest } from '../bizClient'

/** 会员域（fci-crm）对外接口（只读 + 注册/发券/验券；端点以联调为准，网关 /api/crm/**） */
export const listMembers = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/members', params })
export const memberAsset = (id: string) => bizRequest<unknown>('crm', { method: 'GET', url: `/members/${id}:asset` })
export const memberSnapshotByPhone = (phone: string) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/members/by-phone/snapshot', params: { phone } })
export const registerMember = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/members', data: body })
export const issueCoupon = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/coupons:issue', data: body })
export const listUsableCoupons = (params?: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'GET', url: '/coupons:usable', params })
export const verifyCoupon = (body: Record<string, unknown>) =>
  bizRequest<unknown>('crm', { method: 'POST', url: '/coupons:verify', data: body })