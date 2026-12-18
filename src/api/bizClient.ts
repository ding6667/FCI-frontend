import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import { ApiError, toApiError, UNAUTHORIZED_EVENT } from './http'
import { clearTokens, getTokens } from './token'
import type { ApiResult } from './types'

/**
 * 作业台业务域统一请求层（W1）
 *
 * - 后端 9 域经 fci-gateway(9999) 转发：`/api/{mod}/** → lb://fci-{mod}`（StripPrefix=2）
 * - 前端请求 `/api/{mod}/xxx`，网关剥离后转发到服务；需带 Bearer（网关校验 JWT + 权限）
 * - 复用与员工域一致的令牌注入与 401 登出广播；业务失败统一抛 ApiError(code, message)
 *
 * 说明：具体端点路径以各服务对外 REST（@PreAuthorize 保护）为准，见各域 api/*.ts。
 */
export type BizModule = 'art' | 'stk' | 'oms' | 'crm' | 'store' | 'omp' | 'fin' | 'pur'

export const BIZ_MODULE_BASE: Record<BizModule, string> = {
  art: '/api/art',
  stk: '/api/stk',
  oms: '/api/oms',
  crm: '/api/crm',
  store: '/api/store',
  omp: '/api/omp',
  fin: '/api/fin',
  pur: '/api/pur',
}

const biz = axios.create({
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
})

biz.interceptors.request.use((config) => {
  const { accessToken } = getTokens()
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

biz.interceptors.response.use(
  (res) => res,
  (error: AxiosError) => {
    if (error.response?.status === 401) {
      // 作业台不做静默刷新，直接登出回到登录页，避免权限变化后前端状态漂移
      clearTokens()
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    }
    return Promise.reject(error)
  },
)

/** 业务域请求：自动带模块前缀、判 code、剥 data */
export async function bizRequest<T>(module: BizModule, config: AxiosRequestConfig): Promise<T> {
  try {
    const res = await biz.request<ApiResult<T>>({ ...config, baseURL: BIZ_MODULE_BASE[module] })
    const body = res.data
    if (String(body.code) !== '0') {
      throw new ApiError(String(body.code), body.message ?? body.msg ?? '请求失败')
    }
    return body.data as T
  } catch (error) {
    throw toApiError(error)
  }
}