import axios, { type AxiosError, type AxiosRequestConfig, type InternalAxiosRequestConfig } from 'axios'
import { API_BASE_URL, AUTH_BASE_URL } from './env'
import { clearTokens, getTokens, setTokens } from './token'
import type { ApiResult, LoginVO } from './types'

/**
 * 统一请求层（frontend-api-adaptation.md §1 ~ §3、§7）
 *
 * - 业务实例：baseURL = VITE_API_BASE_URL（缺省 /api/employee），注入 Bearer，401 自动刷新重放
 * - 认证实例：baseURL = VITE_AUTH_BASE_URL（缺省同源 /auth），不注入令牌、不做 401 刷新
 *   （登录失败的 AUTH_001 也是 HTTP 401，走刷新会误判成会话过期）
 * - 成功判定：code 是字符串 "0"，不能用 Number/全等 0 判断
 * - 401：先 refreshToken 换新令牌重放一次；仍失败则清空会话并广播登出事件
 */

/** 登录态失效广播：App 层监听后清空 store 并跳回登录页 */
export const UNAUTHORIZED_EVENT = 'fci:unauthorized'

export class ApiError extends Error {
  readonly code: string

  constructor(code: string, message: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

function unwrap<T>(body: ApiResult<T>): T {
  if (String(body.code) !== '0') {
    throw new ApiError(String(body.code), body.message ?? body.msg ?? '请求失败')
  }
  return body.data as T
}

/* ---------------------------- 业务请求实例 ---------------------------- */

const client = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
})

client.interceptors.request.use((config) => {
  const { accessToken } = getTokens()
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

/* ---------------------------- 认证请求实例 ---------------------------- */

const authClient = axios.create({
  baseURL: AUTH_BASE_URL,
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
})

/** 登录：POST /auth/login（JSON），返回令牌与权限码 */
export async function loginRequest(username: string, password: string): Promise<LoginVO> {
  try {
    const res = await authClient.post<ApiResult<LoginVO>>('/auth/login', { username, password })
    return unwrap(res.data)
  } catch (error) {
    throw toApiError(error)
  }
}

/** 刷新：POST /auth/refresh（JSON），返回新令牌（refreshToken 复用） */
export async function refreshRequest(refreshToken: string): Promise<LoginVO> {
  try {
    const res = await authClient.post<ApiResult<LoginVO>>('/auth/refresh', { refreshToken })
    return unwrap(res.data)
  } catch (error) {
    throw toApiError(error)
  }
}

/** 登出：POST /auth/logout（JSON），服务端删除 refreshToken，无需 Bearer */
export async function logoutRequest(refreshToken: string): Promise<void> {
  try {
    const res = await authClient.post<ApiResult<null>>('/auth/logout', { refreshToken })
    unwrap(res.data)
  } catch (error) {
    throw toApiError(error)
  }
}

interface RetriableConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

/** 合并并发刷新：同一时刻只发一次 refresh，其余请求排队等结果 */
let refreshing: Promise<string> | null = null

function refreshAccessToken(): Promise<string> {
  if (!refreshing) {
    refreshing = (async () => {
      const { refreshToken } = getTokens()
      if (!refreshToken) throw new ApiError('COMMON_401', '登录已过期，请重新登录')
      const vo = await refreshRequest(refreshToken)
      setTokens({ accessToken: vo.accessToken, refreshToken: vo.refreshToken, expiresIn: vo.expiresIn })
      return vo.accessToken
    })().finally(() => {
      refreshing = null
    })
  }
  return refreshing
}

client.interceptors.response.use(
  (res) => res,
  async (error: AxiosError) => {
    const status = error.response?.status
    const cfg = error.config as RetriableConfig | undefined

    if (status === 401) {
      if (cfg && !cfg._retry && getTokens().refreshToken) {
        cfg._retry = true
        try {
          const accessToken = await refreshAccessToken()
          cfg.headers.Authorization = `Bearer ${accessToken}`
          return await client.request(cfg)
        } catch {
          /* 刷新失败，走下方登出 */
        }
      }
      clearTokens()
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    }

    return Promise.reject(error)
  },
)

/**
 * 业务请求：自动判 code、剥出 data。
 * 业务失败（HTTP 200 + EMP_xxx）与 403/401 都会抛 ApiError。
 */
export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  try {
    const res = await client.request<ApiResult<T>>(config)
    return unwrap(res.data)
  } catch (error) {
    throw toApiError(error)
  }
}

/** 把任意异常归一成 ApiError，便于页面按 code 分支 */
export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error

  const axiosError = error as AxiosError<{ code?: string; message?: string | null; msg?: string | null }>
  const body = axiosError.response?.data
  if (body && typeof body === 'object' && body.code !== undefined) {
    const code = String(body.code)
    const msg = (body.message ?? body.msg) || '请求失败'
    return new ApiError(code, msg)
  }

  const status = axiosError.response?.status
  if (status === 401) return new ApiError('COMMON_401', '登录已过期，请重新登录')
  if (status === 403) return new ApiError('EMP_403', '无权限访问该功能')
  if (axiosError.code === 'ECONNABORTED') return new ApiError('TIMEOUT', '请求超时，请重试')

  return new ApiError('NETWORK', '网络异常，请检查门店网络后重试')
}