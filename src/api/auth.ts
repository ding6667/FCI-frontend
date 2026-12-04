import { loginRequest, logoutRequest, request, toApiError } from './http'
import { toId } from './normalize'
import { clearTokens, getTokens, setTokens } from './token'
import type { LoginResult } from './types'

/**
 * 认证接口（frontend-api-adaptation.md §2）
 *
 * 登录 POST /auth/login、刷新 POST /auth/refresh、登出 POST /auth/logout 均为 JSON；
 * 返回 ApiResult<LoginVO>，令牌字段为 camelCase（accessToken / refreshToken / expiresIn）。
 */

function normalizeLoginResult(r: LoginResult): LoginResult {
  return {
    ...r,
    empId: toId(r.empId),
    storeId: r.storeId === null || r.storeId === undefined ? null : toId(r.storeId),
    approvalLimit: Number(r.approvalLimit ?? 0),
    roles: Array.isArray(r.roles) ? r.roles : [],
    permissions: Array.isArray(r.permissions) ? r.permissions : [],
  }
}

/**
 * 员工登录：先取令牌，再拉 /auth/me 拿门店、岗位与完整权限集合。
 * 任一步失败都不保留令牌。
 */
export async function login(username: string, password: string): Promise<LoginResult> {
  try {
    const vo = await loginRequest(username, password)
    setTokens({ accessToken: vo.accessToken, refreshToken: vo.refreshToken, expiresIn: vo.expiresIn })
  } catch (error) {
    throw toApiError(error)
  }

  try {
    return await me()
  } catch (error) {
    clearTokens()
    throw toApiError(error)
  }
}

/** 当前登录人：刷新页面后用令牌恢复身份（经 /api/employee → /auth/me） */
export async function me(): Promise<LoginResult> {
  const result = await request<LoginResult>({ url: '/auth/me', method: 'GET' })
  return normalizeLoginResult(result)
}

/** 查询指定员工权限码；空数组表示无权限点，不报错（冒号是路径的一部分） */
export async function employeePermissions(empId: string): Promise<string[]> {
  const codes = await request<string[] | null>({ url: `/employees/${empId}:permissions`, method: 'GET' })
  return Array.isArray(codes) ? codes : []
}

/** 注销：成功与否都清空本地令牌 */
export async function logout(): Promise<void> {
  const { refreshToken } = getTokens()
  try {
    if (refreshToken) await logoutRequest(refreshToken)
  } finally {
    clearTokens()
  }
}