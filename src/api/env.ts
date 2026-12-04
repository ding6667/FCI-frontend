/**
 * 运行模式与基地址（.env 的 VITE_API_MODE / VITE_API_BASE_URL / VITE_AUTH_BASE_URL）
 *
 * - `api`（默认）：登录、员工、角色、权限、审批、审计走 fci-backend 真实接口
 * - `mock`：不依赖后端，全部使用 src/data/mock.ts、src/data/adminMock.ts 的演示数据
 *
 * 商品、库存、订单、会员后端尚未提供，两种模式下都继续使用 mock 数据。
 */
export const API_MODE = ((import.meta.env.VITE_API_MODE as string | undefined) ?? 'api') as 'mock' | 'api'

export const IS_API_MODE = API_MODE === 'api'

/** 业务接口（员工域）：网关 StripPrefix=2 后转发到 fci-employee */
export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? '/api/employee'

/** 认证接口：空串表示同源，由 vite 代理 /auth/** 到网关 */
export const AUTH_BASE_URL = (import.meta.env.VITE_AUTH_BASE_URL as string | undefined) ?? ''