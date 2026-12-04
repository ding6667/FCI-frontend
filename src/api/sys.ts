import { request } from './http'
import { toDate, toDateTime, toId, toIds } from './normalize'
import type {
  ApiPage,
  EmployeeQuery,
  EmployeeSaveCmd,
  EmployeeStatus,
  EmployeeVO,
  OperationLogQuery,
  OperationLogVO,
  PageQuery,
  PermissionVO,
  RoleSaveCmd,
  RoleVO,
} from './types'

/**
 * 员工 / 角色 / 权限点 / 审计接口（design.md §2.2 C-REST@1 #4 ~ #18、#23）
 *
 * 路径与后端契约一致；请求经 /api/employee 前缀转发到 fci-employee。
 * 返回处统一做 ID / 时间归一化（后端 Long 是 number），页面直接用 string。
 */

function normalizeRole(r: RoleVO): RoleVO {
  return { ...r, id: toId(r.id), permIds: toIds(r.permIds) }
}

function normalizeEmployee(e: EmployeeVO): EmployeeVO {
  return {
    ...e,
    id: toId(e.id),
    storeId: e.storeId === null || e.storeId === undefined ? null : toId(e.storeId),
    approvalLimit: Number(e.approvalLimit ?? 0),
    healthCertExpire: toDate(e.healthCertExpire),
    entryDate: toDate(e.entryDate),
    lastLoginTime: toDateTime(e.lastLoginTime),
    roles: Array.isArray(e.roles) ? e.roles.map(normalizeRole) : [],
  }
}

function normalizePermission(p: PermissionVO): PermissionVO {
  return {
    ...p,
    id: toId(p.id),
    parentId: toId(p.parentId),
    children: Array.isArray(p.children) ? p.children.map(normalizePermission) : [],
  }
}

function normalizeLog(l: OperationLogVO): OperationLogVO {
  return {
    ...l,
    id: toId(l.id),
    operatorEmpId: l.operatorEmpId === null || l.operatorEmpId === undefined ? null : toId(l.operatorEmpId),
    targetId: l.targetId === null || l.targetId === undefined ? null : toId(l.targetId),
    createTime: toDateTime(l.createTime) ?? '',
  }
}

/* ------------------------------ 员工档案 ------------------------------ */

export async function employeesPage(query: EmployeeQuery): Promise<ApiPage<EmployeeVO>> {
  const page = await request<ApiPage<EmployeeVO>>({ url: '/employees/page', method: 'GET', params: query })
  return { ...page, records: page.records.map(normalizeEmployee) }
}

/** 详情；员工不存在时服务端返回业务错误码，按 message 展示 */
export async function employeeDetail(empId: string): Promise<EmployeeVO> {
  return normalizeEmployee(await request<EmployeeVO>({ url: `/employees/${empId}`, method: 'GET' }))
}

/** 入职开通账号（#6），返回新员工 ID */
export async function createEmployee(cmd: EmployeeSaveCmd): Promise<string> {
  return toId(await request<string | number>({ url: '/employees', method: 'POST', data: cmd }))
}

/** 资料变更（#7）：empNo / loginName / password 不生效，交由服务端忽略 */
export function updateEmployee(empId: string, cmd: EmployeeSaveCmd): Promise<null> {
  return request<null>({ url: `/employees/${empId}`, method: 'PUT', data: cmd })
}

/** 管理员重置口令（#8） */
export function resetPassword(empId: string, newPassword: string): Promise<null> {
  return request<null>({ url: `/employees/${empId}/password`, method: 'PUT', data: { newPassword } })
}

/** 冻结 / 解冻，仅允许 1↔2；离职必须走 disableOnLeave */
export function updateEmployeeStatus(empId: string, status: Extract<EmployeeStatus, 1 | 2>): Promise<null> {
  return request<null>({ url: `/employees/${empId}/status`, method: 'PUT', data: { status } })
}

/** 离职停用（#10），幂等；存在未完结审批单时返回 EMP_003 */
export function disableOnLeave(empId: string, leaveDate?: string): Promise<null> {
  return request<null>({ url: `/employees/${empId}:disable-on-leave`, method: 'POST', data: { leaveDate } })
}

/** 设定审批额度（#11）：不得为负，且不得超过操作人自身额度（EMP_002） */
export function updateApprovalLimit(empId: string, limit: number): Promise<null> {
  return request<null>({ url: `/employees/${empId}/approval-limit`, method: 'PUT', data: { limit } })
}

/** 员工授权（#12），全量替换语义 */
export function assignRoles(empId: string, roleIds: string[]): Promise<null> {
  return request<null>({ url: `/employees/${empId}/roles`, method: 'PUT', data: { roleIds } })
}

/* ------------------------------ 角色 ------------------------------ */

export async function rolesPage(
  query: PageQuery & { roleName?: string; roleCode?: string },
): Promise<ApiPage<RoleVO>> {
  const page = await request<ApiPage<RoleVO>>({ url: '/roles/page', method: 'GET', params: query })
  return { ...page, records: page.records.map(normalizeRole) }
}

export async function createRole(cmd: RoleSaveCmd): Promise<string> {
  return toId(await request<string | number>({ url: '/roles', method: 'POST', data: cmd }))
}

export function updateRole(roleId: string, cmd: RoleSaveCmd): Promise<null> {
  return request<null>({ url: `/roles/${roleId}`, method: 'PUT', data: cmd })
}

/** 删除角色（#16）：内置角色禁止删除（EMP_004） */
export function deleteRole(roleId: string): Promise<null> {
  return request<null>({ url: `/roles/${roleId}`, method: 'DELETE' })
}

/** 角色授权（#17），全量替换；建议连同父节点一并提交 */
export function assignPermissions(roleId: string, permIds: string[]): Promise<null> {
  return request<null>({ url: `/roles/${roleId}/permissions`, method: 'PUT', data: { permIds } })
}

/* ------------------------------ 权限点 ------------------------------ */

/** 权限树（#18），服务端已按 sortOrder 组装好 children */
export async function permissionTree(): Promise<PermissionVO[]> {
  const tree = await request<PermissionVO[]>({ url: '/permissions/tree', method: 'GET' })
  return Array.isArray(tree) ? tree.map(normalizePermission) : []
}

/* ------------------------------ 审计 ------------------------------ */

export async function operationLogsPage(query: OperationLogQuery): Promise<ApiPage<OperationLogVO>> {
  const page = await request<ApiPage<OperationLogVO>>({
    url: '/operation-logs/page',
    method: 'GET',
    params: query,
  })
  return { ...page, records: page.records.map(normalizeLog) }
}