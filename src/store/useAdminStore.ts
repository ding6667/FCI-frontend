/**
 * 管理台状态（员工域 / SYS）
 *
 * 与作业台分离成独立 store，原因：
 * 1. 管理台的数据量大、更新频繁（分页、筛选、勾选），塞进 useAppStore 会让作业台每改一次 UI 都跟着跑；
 * 2. 管理台是「临时进入」的二级场景，独立 store 便于按需卸载与后续做权限隔离。
 *
 * 双模式：
 * - mock：直接改内存数组，并补一条操作日志，方便断网演示完整闭环；
 * - api：调用 src/api/sys.ts、src/api/approval.ts，成功后重新拉取列表，保证以服务端为准。
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'
import { IS_API_MODE } from '@/api/env'
import { approvalPage, decideApproval } from '@/api/approval'
import {
  assignPermissions as apiAssignPermissions,
  assignRoles as apiAssignRoles,
  createEmployee as apiCreateEmployee,
  createRole as apiCreateRole,
  deleteRole as apiDeleteRole,
  disableOnLeave as apiDisableOnLeave,
  employeeDetail as apiEmployeeDetail,
  employeesPage as apiEmployeesPage,
  operationLogsPage as apiOperationLogsPage,
  permissionTree as apiPermissionTree,
  resetPassword as apiResetPassword,
  rolesPage as apiRolesPage,
  updateApprovalLimit as apiUpdateApprovalLimit,
  updateEmployee as apiUpdateEmployee,
  updateEmployeeStatus as apiUpdateEmployeeStatus,
  updateRole as apiUpdateRole,
} from '@/api/sys'
import type {
  ApprovalVO,
  EmployeeSaveCmd,
  EmployeeStatus,
  EmployeeVO,
  OperationLogVO,
  PermissionVO,
  RoleSaveCmd,
  RoleVO,
} from '@/api/types'
import { APPROVALS, EMPLOYEES, OPERATION_LOGS, PERMISSION_TREE, ROLES } from '@/data/adminMock'

/** 演示模式的操作用户：真实模式由服务端从登录态取，前端不传 operatorEmpId */
const DEMO_OPERATOR = '1'

/** 审批回写时用于日志的「对象类型」文案 */
const BIZ_TARGET: Record<string, string> = {
  PRICE: '批次',
  WASTE: '批次',
  REFUND: '订单',
  RETURN: '订单',
  WEIGHT: '订单',
  TRANSFER: '调拨单',
  PURCHASE: '采购单',
  EXPIRY: '批次',
  INVOICE: '订单',
}

interface LogInput {
  module: string
  action: string
  targetType?: string
  targetId?: string
  before?: Record<string, unknown> | null
  after?: Record<string, unknown> | null
}

const byId = <T extends { id: string }>(list: T[], id: string) => list.find((x) => x.id === id)

const empNoOf = (list: EmployeeVO[], empId: string) => byId(list, empId)?.empNo ?? empId

/** 把接口异常收敛成可展示的一句话，避免出现 "Error: xxx" 这类前缀 */
function errorText(reason: unknown): string {
  return reason instanceof Error ? reason.message : '接口请求失败'
}

/** 演示模式补日志：真实模式由服务端写，前端不再重复上报 */
function demoLog(logs: OperationLogVO[], input: LogInput): OperationLogVO[] {
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const time = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
  const entry: OperationLogVO = {
    id: String(Date.now()),
    operatorEmpId: DEMO_OPERATOR,
    operatorType: 1,
    module: input.module,
    action: input.action,
    targetType: input.targetType ?? null,
    targetId: input.targetId ?? null,
    beforeJson: input.before ? JSON.stringify(input.before) : null,
    afterJson: input.after ? JSON.stringify(input.after) : null,
    clientIp: '10.20.31.14',
    createTime: time,
  }
  return [entry, ...logs].slice(0, 200)
}

export const useAdminStore = defineStore('admin', () => {
  // api 模式未拉到服务端数据前保持空集，避免把演示数据当成真实数据渲染
  const employees = ref<EmployeeVO[]>(IS_API_MODE ? [] : EMPLOYEES)
  const roles = ref<RoleVO[]>(IS_API_MODE ? [] : ROLES)
  // api 模式必须等 /permissions/tree 返回，不允许先用 mock 树顶替
  const permissions = ref<PermissionVO[]>(IS_API_MODE ? [] : PERMISSION_TREE)
  const approvals = ref<ApprovalVO[]>(IS_API_MODE ? [] : APPROVALS)
  const logs = ref<OperationLogVO[]>(IS_API_MODE ? [] : OPERATION_LOGS)
  const loading = ref(false)
  /** 最近一次加载失败的原因，页面据此提示「后端未启动」 */
  const loadError = ref<string | null>(null)

  const refresh = async (permissions: string[] = []) => {
    if (!IS_API_MODE) return
    loading.value = true
    loadError.value = null
    const can = (code: string) => permissions.includes(code)
    // 按当前角色权限按需加载；无权限的接口不发起，避免 403 污染控制台与错误提示。
    const tasks: Promise<unknown>[] = [
      can('employee:list') ? apiEmployeesPage({ current: 1, size: 200 }) : Promise.resolve(null),
      can('role:list') ? apiRolesPage({ current: 1, size: 100 }) : Promise.resolve(null),
      can('perm:list') ? apiPermissionTree() : Promise.resolve(null),
      can('approval:list') ? approvalPage({ current: 1, size: 200 }) : Promise.resolve(null),
      can('audit:read') ? apiOperationLogsPage({ current: 1, size: 200 }) : Promise.resolve(null),
    ]
    const [empR, roleR, treeR, approvalR, logR] = await Promise.allSettled(tasks)
    const errors: string[] = []
    if (empR.status === 'fulfilled' && empR.value) employees.value = (empR.value as { records: EmployeeVO[] }).records
    else if (empR.status === 'rejected') errors.push(`员工：${errorText(empR.reason)}`)
    if (roleR.status === 'fulfilled' && roleR.value) roles.value = (roleR.value as { records: RoleVO[] }).records
    else if (roleR.status === 'rejected') errors.push(`角色：${errorText(roleR.reason)}`)
    if (treeR.status === 'fulfilled' && treeR.value) permissions.value = treeR.value as PermissionVO[]
    else if (treeR.status === 'rejected') errors.push(`权限树：${errorText(treeR.reason)}`)
    if (approvalR.status === 'fulfilled' && approvalR.value) approvals.value = (approvalR.value as { records: ApprovalVO[] }).records
    else if (approvalR.status === 'rejected') errors.push(`审批：${errorText(approvalR.reason)}`)
    if (logR.status === 'fulfilled' && logR.value) logs.value = (logR.value as { records: OperationLogVO[] }).records
    else if (logR.status === 'rejected') errors.push(`日志：${errorText(logR.reason)}`)
    loading.value = false
    loadError.value = errors.length ? errors.join('；') : null
  }

  const loadPermissionTree = async () => {
    if (!IS_API_MODE) return
    try {
      const tree = await apiPermissionTree()
      permissions.value = tree
    } catch (err) {
      loadError.value = `权限树：${errorText(err)}`
    }
  }

  /* ----------------------------- 员工 ----------------------------- */

  const loadEmployee = async (empId: string): Promise<EmployeeVO | null> => {
    if (!IS_API_MODE) return byId(employees.value, empId) ?? null
    try {
      const vo = await apiEmployeeDetail(empId)
      employees.value = employees.value.map((e) => (e.id === empId ? vo : e))
      return vo
    } catch {
      return byId(employees.value, empId) ?? null
    }
  }

  const saveEmployee = async (cmd: EmployeeSaveCmd, empId?: string) => {
    if (IS_API_MODE) {
      if (empId) await apiUpdateEmployee(empId, cmd)
      else await apiCreateEmployee(cmd)
      await refresh()
      return
    }
    if (empId) {
      const before = byId(employees.value, empId)
      const roleList = (cmd.roleIds ?? before?.roles.map((r) => r.id) ?? [])
        .map((id) => byId(roles.value, id))
        .filter((r): r is RoleVO => Boolean(r))
      employees.value = employees.value.map((e) =>
        e.id === empId
          ? {
              ...e,
              empName: cmd.empName,
              phone: cmd.phone,
              jobTitle: cmd.jobTitle ?? e.jobTitle,
              loginName: cmd.loginName,
              healthCertNo: cmd.healthCertNo ?? e.healthCertNo,
              healthCertExpire: cmd.healthCertExpire ?? e.healthCertExpire,
              entryDate: cmd.entryDate ?? e.entryDate,
              roles: roleList.length ? roleList : e.roles,
            }
          : e,
      )
      logs.value = demoLog(logs.value, {
        module: '员工档案',
        action: 'EMP_UPDATE',
        targetType: '员工',
        targetId: before?.empNo ?? empId,
        before: before ? { empName: before.empName, jobTitle: before.jobTitle, phone: before.phone } : null,
        after: { empName: cmd.empName, jobTitle: cmd.jobTitle, phone: cmd.phone },
      })
      return
    }
    const nextId = String(Math.max(...employees.value.map((e) => Number(e.id)), 0) + 1)
    const roleList = (cmd.roleIds ?? []).map((id) => byId(roles.value, id)).filter((r): r is RoleVO => Boolean(r))
    const created: EmployeeVO = {
      id: nextId,
      empNo: cmd.empNo,
      empName: cmd.empName,
      phone: cmd.phone,
      storeId: cmd.storeId ?? '1',
      storeName: '望江路店 · A01',
      loginName: cmd.loginName,
      jobTitle: cmd.jobTitle ?? null,
      approvalLimit: 0,
      healthCertNo: cmd.healthCertNo ?? null,
      healthCertExpire: cmd.healthCertExpire ?? null,
      entryDate: cmd.entryDate ?? null,
      status: 1,
      lastLoginTime: null,
      roles: roleList,
    }
    employees.value = [created, ...employees.value]
    logs.value = demoLog(logs.value, {
      module: '员工档案',
      action: 'EMP_CREATE',
      targetType: '员工',
      targetId: cmd.empNo,
      after: { empName: cmd.empName, empNo: cmd.empNo, jobTitle: cmd.jobTitle, loginName: cmd.loginName },
    })
  }

  const resetPassword = async (empId: string, newPassword: string) => {
    if (IS_API_MODE) {
      await apiResetPassword(empId, newPassword)
      return
    }
    logs.value = demoLog(logs.value, {
      module: '员工档案',
      action: 'PWD_RESET',
      targetType: '员工',
      targetId: empNoOf(employees.value, empId),
      after: { resetBy: '门店管理员' },
    })
  }

  const updateStatus = async (empId: string, status: Extract<EmployeeStatus, 1 | 2>) => {
    if (IS_API_MODE) {
      await apiUpdateEmployeeStatus(empId, status)
      await refresh()
      return
    }
    const before = byId(employees.value, empId)
    employees.value = employees.value.map((e) => (e.id === empId ? { ...e, status } : e))
    logs.value = demoLog(logs.value, {
      module: '员工档案',
      action: 'EMP_STATUS',
      targetType: '员工',
      targetId: before?.empNo ?? empId,
      before: { status: before?.status },
      after: { status },
    })
  }

  const disableOnLeave = async (empId: string, leaveDate?: string) => {
    if (IS_API_MODE) {
      await apiDisableOnLeave(empId, leaveDate)
      await refresh()
      return
    }
    const before = byId(employees.value, empId)
    employees.value = employees.value.map((e) => (e.id === empId ? { ...e, status: 0 } : e))
    logs.value = demoLog(logs.value, {
      module: '员工档案',
      action: 'EMP_LEAVE',
      targetType: '员工',
      targetId: before?.empNo ?? empId,
      before: { status: before?.status },
      after: { status: 0, leaveDate: leaveDate ?? '' },
    })
  }

  const updateQuota = async (empId: string, limit: number) => {
    if (IS_API_MODE) {
      await apiUpdateApprovalLimit(empId, limit)
      await refresh()
      return
    }
    const before = byId(employees.value, empId)
    employees.value = employees.value.map((e) => (e.id === empId ? { ...e, approvalLimit: limit } : e))
    logs.value = demoLog(logs.value, {
      module: '员工档案',
      action: 'QUOTA_CHANGE',
      targetType: '员工',
      targetId: before?.empNo ?? empId,
      before: { approvalLimit: before?.approvalLimit },
      after: { approvalLimit: limit },
    })
  }

  const assignRoles = async (empId: string, roleIds: string[]) => {
    if (IS_API_MODE) {
      await apiAssignRoles(empId, roleIds)
      await refresh()
      return
    }
    const before = byId(employees.value, empId)
    const roleList = roleIds.map((id) => byId(roles.value, id)).filter((r): r is RoleVO => Boolean(r))
    employees.value = employees.value.map((e) => (e.id === empId ? { ...e, roles: roleList } : e))
    logs.value = demoLog(logs.value, {
      module: '员工档案',
      action: 'ROLE_ASSIGN',
      targetType: '员工',
      targetId: before?.empNo ?? empId,
      before: { roleIds: before?.roles.map((r) => r.id) },
      after: { roleIds },
    })
  }

  /* ----------------------------- 角色 ----------------------------- */

  const saveRole = async (cmd: RoleSaveCmd, roleId?: string): Promise<string> => {
    if (IS_API_MODE) {
      if (roleId) {
        await apiUpdateRole(roleId, cmd)
        await refresh()
        return roleId
      }
      const newId = await apiCreateRole(cmd)
      await refresh()
      return newId
    }
    if (roleId) {
      const before = byId(roles.value, roleId)
      roles.value = roles.value.map((r) =>
        r.id === roleId
          ? { ...r, roleName: cmd.roleName, roleCode: cmd.roleCode, dataScope: cmd.dataScope ?? r.dataScope, remark: cmd.remark ?? r.remark, status: cmd.status ?? r.status }
          : r,
      )
      logs.value = demoLog(logs.value, {
        module: '角色权限',
        action: 'ROLE_SAVE',
        targetType: '角色',
        targetId: before?.roleCode ?? roleId,
        before: before ? { roleName: before.roleName, dataScope: before.dataScope } : null,
        after: { roleName: cmd.roleName, dataScope: cmd.dataScope },
      })
      return roleId
    }
    const nextId = String(Math.max(...roles.value.map((r) => Number(r.id)), 0) + 1)
    const created: RoleVO = {
      id: nextId,
      roleCode: cmd.roleCode,
      roleName: cmd.roleName,
      dataScope: cmd.dataScope ?? 'STORE',
      status: cmd.status ?? 1,
      isBuiltin: 0,
      remark: cmd.remark ?? null,
      permIds: [],
    }
    roles.value = [...roles.value, created]
    logs.value = demoLog(logs.value, {
      module: '角色权限',
      action: 'ROLE_SAVE',
      targetType: '角色',
      targetId: cmd.roleCode,
      after: { roleCode: cmd.roleCode, roleName: cmd.roleName, dataScope: created.dataScope },
    })
    return nextId
  }

  const removeRole = async (roleId: string) => {
    if (IS_API_MODE) {
      await apiDeleteRole(roleId)
      await refresh()
      return
    }
    const target = byId(roles.value, roleId)
    roles.value = roles.value.filter((r) => r.id !== roleId)
    logs.value = demoLog(logs.value, {
      module: '角色权限',
      action: 'ROLE_SAVE',
      targetType: '角色',
      targetId: target?.roleCode ?? roleId,
      before: target ? { roleName: target.roleName, permIds: target.permIds } : null,
      after: { deleted: true },
    })
  }

  const assignPermissions = async (roleId: string, permIds: string[]) => {
    if (IS_API_MODE) {
      await apiAssignPermissions(roleId, permIds)
      await refresh()
      return
    }
    const before = byId(roles.value, roleId)
    roles.value = roles.value.map((r) => (r.id === roleId ? { ...r, permIds } : r))
    logs.value = demoLog(logs.value, {
      module: '角色权限',
      action: 'ROLE_PERM_ASSIGN',
      targetType: '角色',
      targetId: before?.roleCode ?? roleId,
      before: { permIds: before?.permIds },
      after: { permIds },
    })
  }

  /* ----------------------------- 审批 ----------------------------- */

  const decide = async (approvalNo: string, result: 'PASS' | 'REJECT', remark?: string) => {
    if (IS_API_MODE) {
      await decideApproval(approvalNo, { result, remark })
      await refresh()
      return
    }
    const before = approvals.value.find((a) => a.approvalNo === approvalNo)
    const now = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    const time = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
    approvals.value = approvals.value.map((a) =>
      a.approvalNo === approvalNo
        ? {
            ...a,
            approveResult: result === 'PASS' ? 1 : 2,
            approveTime: time,
            approveRemark: remark ?? null,
            approverEmpId: DEMO_OPERATOR,
            approverEmpName: '示例店长',
          }
        : a,
    )
    logs.value = demoLog(logs.value, {
      module: '审批',
      action: 'APPROVAL_DECIDE',
      targetType: '审批单',
      targetId: approvalNo,
      before: { approveResult: before?.approveResult ?? 0 },
      after: { approveResult: result === 'PASS' ? 1 : 2, remark: remark ?? '' },
    })
  }

  const recordApproval = (approval: ApprovalVO) => {
    approvals.value = approvals.value.some((a) => a.approvalNo === approval.approvalNo)
      ? approvals.value
      : [approval, ...approvals.value]
    logs.value = demoLog(logs.value, {
      module: '审批',
      action: 'APPROVAL_SUBMIT',
      targetType: BIZ_TARGET[approval.bizType] ?? '业务单',
      targetId: approval.bizNo ?? approval.bizId,
      after: { approvalNo: approval.approvalNo, applyAmount: approval.applyAmount },
    })
  }

  return {
    employees,
    roles,
    permissions,
    approvals,
    logs,
    loading,
    loadError,
    refresh,
    loadPermissionTree,
    loadEmployee,
    saveEmployee,
    resetPassword,
    updateStatus,
    disableOnLeave,
    updateQuota,
    assignRoles,
    saveRole,
    removeRole,
    assignPermissions,
    decide,
    recordApproval,
  }
})
