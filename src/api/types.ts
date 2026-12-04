/**
 * 员工系统（SYS）接口类型定义
 * 权威来源：fci-backend 已实现接口（design.md §2.2 C-REST@1、AuthController）
 *
 * 约定：
 * - 成功返回体 `{ code: "0", message: "ok", data }`，失败 code 为业务字符串（AUTH_xxx / EMP_xxx / APR_xxx / COMMON_xxx）
 * - 后端未配置 Long→String，Long 在 JSON 中是 number；前端仍按 string 声明，
 *   在 src/api/normalize.ts 的归一化处统一转为 string，页面无需感知
 * - BigDecimal 为 JSON number，计算时转分处理
 * - LocalDateTime 为 "yyyy-MM-dd HH:mm:ss"，LocalDate 为 "yyyy-MM-dd"
 */

/** 后端统一返回体：成功 code="0"(字符串)，业务失败 code="EMP_xxx"(字符串) */
export interface ApiResult<T> {
  code: string
  message: string | null
  data: T
  /** 旧字段兼容：message 缺失时回退读取 */
  msg?: string | null
  traceId?: string | null
}

/** MyBatis-Plus 分页体：只需依赖这五个字段，其余为元数据 */
export interface ApiPage<T> {
  records: T[]
  total: number | string
  size: number | string
  current: number | string
  pages: number | string
}

export interface PageQuery {
  current?: number
  size?: number
}

/* ------------------------------ 认证 ------------------------------ */

/** 登录 / 刷新返回的令牌结构（camelCase） */
export interface LoginVO {
  accessToken: string
  refreshToken: string
  /** 秒 */
  expiresIn: number
  user: { id: number; name: string; storeId?: number | null }
  permissions: string[]
}

export interface TokenResponse {
  accessToken: string
  refreshToken: string
  /** 秒 */
  expiresIn: number
}

export interface LoginResult {
  empId: string
  empNo: string
  empName: string
  loginName: string
  storeId?: string | null
  storeName?: string | null
  jobTitle?: string | null
  approvalLimit: number
  roles: string[]
  permissions: string[]
}

/* ------------------------------ 员工 ------------------------------ */

/** 0 离职 / 1 在职 / 2 冻结 */
export type EmployeeStatus = 0 | 1 | 2

export interface EmployeeVO {
  id: string
  empNo: string
  empName: string
  phone: string
  storeId?: string | null
  storeName?: string | null
  loginName: string
  jobTitle?: string | null
  approvalLimit: number
  healthCertNo?: string | null
  healthCertExpire?: string | null
  entryDate?: string | null
  status: EmployeeStatus
  lastLoginTime?: string | null
  roles: RoleVO[]
}

export interface EmployeeQuery extends PageQuery {
  empNo?: string
  empName?: string
  phone?: string
  storeId?: string
  status?: EmployeeStatus
  jobTitle?: string
}

export interface EmployeeSaveCmd {
  empNo: string
  empName: string
  phone: string
  storeId?: string
  loginName: string
  password?: string
  jobTitle?: string
  healthCertNo?: string
  healthCertExpire?: string
  entryDate?: string
  roleIds?: string[]
}

/* ------------------------------ 角色与权限 ------------------------------ */

export type DataScope = 'ALL' | 'REGION' | 'STORE' | 'SELF'

export interface RoleVO {
  id: string
  roleCode: string
  roleName: string
  dataScope: DataScope
  remark?: string | null
  status: number
  isBuiltin: number
  permIds: string[]
}

export interface RoleSaveCmd {
  roleCode: string
  roleName: string
  dataScope?: DataScope
  remark?: string
  status?: number
}

/** 1 菜单 / 2 按钮 / 3 接口 */
export type PermType = 1 | 2 | 3

export interface PermissionVO {
  id: string
  permCode: string
  permName: string
  permType: PermType
  parentId: string
  apiPath?: string | null
  sortOrder?: number | null
  children: PermissionVO[]
}

/* ------------------------------ 审批 ------------------------------ */

export type BizType =
  | 'PRICE'
  | 'WASTE'
  | 'REFUND'
  | 'RETURN'
  | 'WEIGHT'
  | 'TRANSFER'
  | 'PURCHASE'
  | 'EXPIRY'
  | 'INVOICE'

/** 0 待审 / 1 通过 / 2 驳回 / 3 撤回（保留） */
export type ApproveResult = 0 | 1 | 2 | 3

export interface ApprovalSubmitCmd {
  bizType: BizType
  bizId: string
  bizNo?: string
  applyEmpId: string
  applyAmount: number
  /** 业务快照，必须是 JSON.stringify 后的字符串 */
  snapshotJson: string
}

export interface DecideCmd {
  result: 'PASS' | 'REJECT'
  remark?: string
}

export interface ApprovalVO {
  id: string
  approvalNo: string
  bizType: BizType
  bizId: string
  bizNo?: string | null
  applyEmpId: string
  applyEmpName?: string | null
  applyAmount: number
  needLevel: 1 | 2
  approverEmpId?: string | null
  approverEmpName?: string | null
  approveResult: ApproveResult
  approveTime?: string | null
  approveRemark?: string | null
  snapshotJson?: string | null
  createTime: string
}

export interface ApprovalQuery extends PageQuery {
  bizType?: BizType
  approveResult?: ApproveResult
  approverEmpId?: string
  applyEmpId?: string
  bizNo?: string
}

/* ------------------------------ 审计 ------------------------------ */

export interface OperationLogVO {
  id: string
  operatorEmpId?: string | null
  operatorType: number
  module: string
  action: string
  targetType?: string | null
  targetId?: string | null
  beforeJson?: string | null
  afterJson?: string | null
  clientIp?: string | null
  createTime: string
}

export interface OperationLogQuery extends PageQuery {
  module?: string
  action?: string
  targetType?: string
  targetId?: string
  startTime?: string
  endTime?: string
}
/* ------------------------------ 人事：班次 ------------------------------ */

export interface ShiftVO {
  id: string
  storeId: string
  shiftCode: string
  shiftName: string
  /** "HH:mm"（后端 LocalTime 已在 api 层截断） */
  startTime: string
  endTime: string
  breakMinutes: number
  /** 0 否 / 1 是 */
  crossDay: 0 | 1
  /** 1 启用 / 0 停用 */
  status: number
  remark?: string | null
}

export interface ShiftSaveCmd {
  storeId: string
  shiftCode: string
  shiftName: string
  /** "HH:mm" */
  startTime: string
  endTime: string
  breakMinutes?: number
  crossDay?: 0 | 1
  remark?: string
}

/* ------------------------------ 人事：排班 ------------------------------ */

/** 0 草稿 / 1 发布 / 2 锁定 */
export type ScheduleStatus = 0 | 1 | 2

export interface ScheduleItemCmd {
  employeeId: string
  /** "yyyy-MM-dd" */
  workDate: string
  shiftId: string
}

export interface ScheduleBatchCmd {
  storeId: string
  items: ScheduleItemCmd[]
}

export interface ScheduleCopyCmd {
  storeId: string
  fromWeekStart: string
  toWeekStart: string
}

export interface BatchFailure {
  employeeId: string
  workDate: string | null
  code: string
  message: string
}

export interface BatchResult {
  successCount: number
  failures: BatchFailure[]
}

export interface ScheduleVO {
  id: string
  storeId: string
  employeeId: string
  empName?: string | null
  workDate: string | null
  shiftId: string
  shiftCode?: string | null
  shiftName?: string | null
  startTime: string
  endTime: string
  status: ScheduleStatus
  remark?: string | null
  publishedTime?: string | null
}

/* ------------------------------ 人事：考勤 ------------------------------ */

export interface AttendanceImportItem {
  employeeNo: string
  /** "yyyy-MM-dd HH:mm:ss" */
  punchTime: string
  deviceId?: string
}

export interface AttendanceImportFailure {
  employeeNo?: string | null
  punchTime: string | null
  code: string
  message: string
}

export interface AttendanceImportResult {
  accepted: number
  skipped: number
  failures: AttendanceImportFailure[]
}

export interface AttendanceQuery extends PageQuery {
  storeId?: string
  employeeId?: string
  startDate?: string
  endDate?: string
  absentFlag?: 0 | 1
}

export interface AttendanceVO {
  id: string
  employeeId: string
  empNo?: string | null
  empName?: string | null
  storeId: string
  workDate: string | null
  shouldMinutes: number
  actualMinutes: number
  lateMinutes: number
  earlyMinutes: number
  /** 0 否 / 1 是 */
  absentFlag: 0 | 1
  overtimeMinutes: number
  /** 0 否 / 1 是 */
  lockedFlag: 0 | 1
  source: number
}

export interface AttendanceSummaryVO {
  /** 出勤率，0 ~ 1 */
  attendanceRate: number
  totalMinutes: number
  overtimeMinutes: number
  lateCount: number
  absentCount: number
}

export interface AttendanceSummaryQuery {
  storeId?: string
  employeeId?: string
  startDate: string
  endDate: string
}

export interface AttendanceFixCmd {
  shouldMinutes?: number
  actualMinutes?: number
  lateMinutes?: number
  earlyMinutes?: number
  absentFlag?: 0 | 1
  overtimeMinutes?: number
  remark?: string
}

export interface AttendancePatchCmd {
  employeeId: string
  /** "yyyy-MM-dd" */
  workDate: string
  /** "yyyy-MM-dd HH:mm:ss" */
  punchTime: string
  reason?: string
}

/* ------------------------------ 人事：请假 ------------------------------ */

export type LeaveType =
  | 'ANNUAL'
  | 'SICK'
  | 'PERSONAL'
  | 'MARRIAGE'
  | 'FUNERAL'
  | 'MATERNITY'
  | 'COMPENSATORY'

/** 0 待审 / 1 通过 / 2 驳回 / 3 撤销 */
export type LeaveStatus = 0 | 1 | 2 | 3

export interface LeaveSubmitCmd {
  /** 空 = 本人 */
  employeeId?: string
  leaveType: LeaveType
  /** "yyyy-MM-dd HH:mm:ss" */
  startTime: string
  endTime: string
  reason?: string
  attachment?: string
}

export interface LeaveSubmitResult {
  id: string
  approvalNo: string
}

export interface LeaveVO {
  id: string
  employeeId: string
  empName?: string | null
  leaveType: LeaveType
  startTime: string | null
  endTime: string | null
  durationHours: number
  reason?: string | null
  attachment?: string | null
  approvalNo?: string | null
  status: LeaveStatus
  createTime: string | null
}

export interface LeaveQuery extends PageQuery {
  employeeId?: string
  storeId?: string
  status?: LeaveStatus
  startDate?: string
  endDate?: string
}

export interface LeaveBalanceVO {
  id: string
  employeeId: string
  leaveType: LeaveType
  year: number
  totalHours: number
  usedHours: number
  availableHours: number
}

/* ------------------------------ 人事：证照 ------------------------------ */

export type CertType = 'HEALTH' | 'ONBOARD' | 'TRAINING' | 'OTHER'

export interface CertificateVO {
  id: string
  employeeId: string
  certType: CertType
  certNo?: string | null
  issuer?: string | null
  validFrom: string | null
  validTo: string | null
  attachment?: string | null
  /** 距到期剩余天数，已过期为负数；无到期日时为 null */
  remainingDays: number | null
  createTime: string | null
}

export interface CertificateSaveCmd {
  employeeId: string
  certType: CertType
  certNo?: string
  issuer?: string
  /** "yyyy-MM-dd" */
  validFrom?: string
  validTo?: string
  attachment?: string
}

/* ------------------------------ 人事：档案扩展 ------------------------------ */

export interface EmployeeProfileVO {
  id: string
  empNo: string
  empName: string
  storeId?: string | null
  storeName?: string | null
  jobTitle?: string | null
  status: number
  entryDate: string | null
  /** 脱敏身份证号 */
  idCard?: string | null
  /** 1 男 / 2 女 */
  gender?: number | null
  birthDate: string | null
  emergencyContact?: string | null
  emergencyPhone?: string | null
  address?: string | null
  /** 1 全职 / 2 兼职 / 3 小时工 */
  employmentType?: number | null
  probationEnd: string | null
  contractStart: string | null
  contractEnd: string | null
  leaveDate: string | null
  certificates: CertificateVO[]
  supervisorName?: string | null
}

export interface EmployeeProfileSaveCmd {
  idCard?: string
  gender?: number
  birthDate?: string
  emergencyContact?: string
  emergencyPhone?: string
  address?: string
  employmentType?: number
  probationEnd?: string
  contractStart?: string
  contractEnd?: string
  leaveDate?: string
  leaveReason?: string
  supervisorId?: string
  /** 0 否 / 1 是 */
  rehireFlag?: 0 | 1
}