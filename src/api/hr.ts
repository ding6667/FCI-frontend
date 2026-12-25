import { request } from './http'
import { toDate, toDateTime, toId } from './normalize'
import type {
  ApiPage,
  AttendanceFixCmd,
  AttendanceImportItem,
  AttendanceImportResult,
  AttendancePatchCmd,
  AttendanceQuery,
  AttendanceSummaryQuery,
  AttendanceSummaryVO,
  AttendanceVO,
  BatchFailure,
  BatchResult,
  CertificateSaveCmd,
  CertificateVO,
  EmployeeProfileSaveCmd,
  EmployeeProfileVO,
  LeaveBalanceVO,
  LeaveQuery,
  LeaveSubmitCmd,
  LeaveSubmitResult,
  LeaveVO,
  ScheduleBatchCmd,
  ScheduleCopyCmd,
  ScheduleVO,
  ShiftSaveCmd,
  ShiftVO,
} from './types'

/**
 * 二期人事接口（frontend-hr-and-fixes.md §3、§4）
 *
 * 路径与后端 fci-employee 控制器一致；返回处统一归一化：
 * Long → string（toId）、LocalTime "HH:mm:ss" → "HH:mm"（toTime）、
 * LocalDate/LocalDateTime 沿用 normalize.ts，BigDecimal/Integer → number。
 */

/** LocalTime → "HH:mm"；null / 空 → '' */
function toTime(v: unknown): string {
  if (v === null || v === undefined || v === '') return ''
  return String(v).slice(0, 5)
}

/** 可空 ID：null / undefined 原样为 null */
function toIdOrNull(v: unknown): string | null {
  return v === null || v === undefined || v === '' ? null : toId(v)
}

/** BigDecimal / Integer / Long 数值字段 → number */
function toNum(v: unknown): number {
  const n = Number(v)
  return Number.isFinite(n) ? n : 0
}

function toFlag(v: unknown): 0 | 1 {
  return toNum(v) === 1 ? 1 : 0
}

function normalizeShift(s: ShiftVO): ShiftVO {
  return {
    ...s,
    id: toId(s.id),
    storeId: toId(s.storeId),
    startTime: toTime(s.startTime),
    endTime: toTime(s.endTime),
    breakMinutes: toNum(s.breakMinutes),
    crossDay: toFlag(s.crossDay),
    status: toNum(s.status),
  }
}

function normalizeSchedule(s: ScheduleVO): ScheduleVO {
  return {
    ...s,
    id: toId(s.id),
    storeId: toId(s.storeId),
    employeeId: toId(s.employeeId),
    shiftId: toId(s.shiftId),
    workDate: toDate(s.workDate),
    startTime: toTime(s.startTime),
    endTime: toTime(s.endTime),
    status: toNum(s.status) as ScheduleVO['status'],
    publishedTime: toDateTime(s.publishedTime),
  }
}

function normalizeBatchFailure(f: BatchFailure): BatchFailure {
  return {
    employeeId: toId(f.employeeId),
    workDate: toDate(f.workDate),
    code: String(f.code ?? ''),
    message: String(f.message ?? ''),
  }
}

function normalizeBatchResult(r: BatchResult): BatchResult {
  return {
    successCount: toNum(r.successCount),
    failures: Array.isArray(r.failures) ? r.failures.map(normalizeBatchFailure) : [],
  }
}

function normalizeAttendance(a: AttendanceVO): AttendanceVO {
  return {
    ...a,
    id: toId(a.id),
    employeeId: toId(a.employeeId),
    storeId: toId(a.storeId),
    workDate: toDate(a.workDate),
    shouldMinutes: toNum(a.shouldMinutes),
    actualMinutes: toNum(a.actualMinutes),
    lateMinutes: toNum(a.lateMinutes),
    earlyMinutes: toNum(a.earlyMinutes),
    absentFlag: toFlag(a.absentFlag),
    overtimeMinutes: toNum(a.overtimeMinutes),
    lockedFlag: toFlag(a.lockedFlag),
    source: toNum(a.source),
  }
}

function normalizeImportResult(r: AttendanceImportResult): AttendanceImportResult {
  return {
    accepted: toNum(r.accepted),
    skipped: toNum(r.skipped),
    failures: Array.isArray(r.failures)
      ? r.failures.map((f) => ({
          employeeNo: f.employeeNo ?? null,
          punchTime: toDateTime(f.punchTime),
          code: String(f.code ?? ''),
          message: String(f.message ?? ''),
        }))
      : [],
  }
}

function normalizeLeave(l: LeaveVO): LeaveVO {
  return {
    ...l,
    id: toId(l.id),
    employeeId: toId(l.employeeId),
    startTime: toDateTime(l.startTime),
    endTime: toDateTime(l.endTime),
    durationHours: toNum(l.durationHours),
    status: toNum(l.status) as LeaveVO['status'],
    createTime: toDateTime(l.createTime),
  }
}

function normalizeLeaveBalance(b: LeaveBalanceVO): LeaveBalanceVO {
  return {
    ...b,
    id: toId(b.id),
    employeeId: toId(b.employeeId),
    year: toNum(b.year),
    totalHours: toNum(b.totalHours),
    usedHours: toNum(b.usedHours),
    availableHours: toNum(b.availableHours),
  }
}

function normalizeCertificate(c: CertificateVO): CertificateVO {
  return {
    ...c,
    id: toId(c.id),
    employeeId: toId(c.employeeId),
    validFrom: toDate(c.validFrom),
    validTo: toDate(c.validTo),
    remainingDays: c.remainingDays === null || c.remainingDays === undefined ? null : toNum(c.remainingDays),
    createTime: toDateTime(c.createTime),
  }
}

function normalizeProfile(p: EmployeeProfileVO): EmployeeProfileVO {
  return {
    ...p,
    id: toId(p.id),
    storeId: toIdOrNull(p.storeId),
    entryDate: toDate(p.entryDate),
    birthDate: toDate(p.birthDate),
    probationEnd: toDate(p.probationEnd),
    contractStart: toDate(p.contractStart),
    contractEnd: toDate(p.contractEnd),
    leaveDate: toDate(p.leaveDate),
    certificates: Array.isArray(p.certificates) ? p.certificates.map(normalizeCertificate) : [],
  }
}

/* ------------------------------ 班次 ------------------------------ */

export async function listShifts(storeId?: string): Promise<ShiftVO[]> {
  const list = await request<ShiftVO[]>({ url: '/shifts', method: 'GET', params: { storeId } })
  return Array.isArray(list) ? list.map(normalizeShift) : []
}

export async function createShift(cmd: ShiftSaveCmd): Promise<string> {
  return toId(await request<string | number>({ url: '/shifts', method: 'POST', data: cmd }))
}

export function updateShift(id: string, cmd: ShiftSaveCmd): Promise<null> {
  return request<null>({ url: `/shifts/${id}`, method: 'PUT', data: cmd })
}

export function deleteShift(id: string): Promise<null> {
  return request<null>({ url: `/shifts/${id}`, method: 'DELETE' })
}

/* ------------------------------ 排班 ------------------------------ */

export async function listSchedules(q: {
  storeId?: string
  startDate: string
  endDate: string
}): Promise<ScheduleVO[]> {
  const list = await request<ScheduleVO[]>({ url: '/schedules', method: 'GET', params: q })
  return Array.isArray(list) ? list.map(normalizeSchedule) : []
}

export async function batchSchedules(cmd: ScheduleBatchCmd): Promise<BatchResult> {
  return normalizeBatchResult(await request<BatchResult>({ url: '/schedules:batch', method: 'POST', data: cmd }))
}

export async function copyWeek(cmd: ScheduleCopyCmd): Promise<BatchResult> {
  return normalizeBatchResult(await request<BatchResult>({ url: '/schedules:copy', method: 'POST', data: cmd }))
}

export function publishSchedule(id: string): Promise<null> {
  return request<null>({ url: `/schedules/${id}:publish`, method: 'POST' })
}

export function lockSchedule(id: string): Promise<null> {
  return request<null>({ url: `/schedules/${id}:lock`, method: 'POST' })
}

export async function mySchedules(q: { startDate: string; endDate: string }): Promise<ScheduleVO[]> {
  const list = await request<ScheduleVO[]>({ url: '/schedules/mine', method: 'GET', params: q })
  return Array.isArray(list) ? list.map(normalizeSchedule) : []
}

/* ------------------------------ 考勤 ------------------------------ */

export async function importAttendance(items: AttendanceImportItem[]): Promise<AttendanceImportResult> {
  const r = await request<AttendanceImportResult>({ url: '/attendance:import', method: 'POST', data: items })
  return normalizeImportResult(r)
}

export async function attendancePage(q: AttendanceQuery): Promise<ApiPage<AttendanceVO>> {
  const page = await request<ApiPage<AttendanceVO>>({ url: '/attendance/page', method: 'GET', params: q })
  return { ...page, records: Array.isArray(page.records) ? page.records.map(normalizeAttendance) : [] }
}

export async function attendanceSummary(q: AttendanceSummaryQuery): Promise<AttendanceSummaryVO> {
  const s = await request<AttendanceSummaryVO>({ url: '/attendance/summary', method: 'GET', params: q })
  return {
    attendanceRate: toNum(s.attendanceRate),
    totalMinutes: toNum(s.totalMinutes),
    overtimeMinutes: toNum(s.overtimeMinutes),
    lateCount: toNum(s.lateCount),
    absentCount: toNum(s.absentCount),
  }
}

export function fixAttendance(id: string, cmd: AttendanceFixCmd): Promise<null> {
  return request<null>({ url: `/attendance/${id}:fix`, method: 'POST', data: cmd })
}

export async function patchAttendance(cmd: AttendancePatchCmd): Promise<string> {
  return toId(await request<string | number>({ url: '/attendance:patch', method: 'POST', data: cmd }))
}

export async function myAttendance(q: { startDate: string; endDate: string }): Promise<AttendanceVO[]> {
  const list = await request<AttendanceVO[]>({ url: '/attendance/mine', method: 'GET', params: q })
  return Array.isArray(list) ? list.map(normalizeAttendance) : []
}

/* ------------------------------ 请假 ------------------------------ */

export async function submitLeave(cmd: LeaveSubmitCmd): Promise<LeaveSubmitResult> {
  const vo = await request<LeaveVO>({ url: '/leaves', method: 'POST', data: cmd })
  return { id: toId(vo.id), approvalNo: vo.approvalNo ?? '' }
}

export function cancelLeave(id: string): Promise<null> {
  return request<null>({ url: `/leaves/${id}:cancel`, method: 'POST' })
}

export async function leavePage(q: LeaveQuery): Promise<ApiPage<LeaveVO>> {
  const page = await request<ApiPage<LeaveVO>>({ url: '/leaves/page', method: 'GET', params: q })
  return { ...page, records: Array.isArray(page.records) ? page.records.map(normalizeLeave) : [] }
}

export async function leaveBalance(employeeId?: string, year?: number): Promise<LeaveBalanceVO[]> {
  const list = await request<LeaveBalanceVO[]>({
    url: '/leaves/balance',
    method: 'GET',
    params: { employeeId, year },
  })
  return Array.isArray(list) ? list.map(normalizeLeaveBalance) : []
}

/* ------------------------------ 证照 ------------------------------ */

export async function listCertificates(employeeId?: string): Promise<CertificateVO[]> {
  const list = await request<CertificateVO[]>({ url: '/certificates', method: 'GET', params: { employeeId } })
  return Array.isArray(list) ? list.map(normalizeCertificate) : []
}

export async function createCertificate(cmd: CertificateSaveCmd): Promise<string> {
  return toId(await request<string | number>({ url: '/certificates', method: 'POST', data: cmd }))
}

export function updateCertificate(id: string, cmd: CertificateSaveCmd): Promise<null> {
  return request<null>({ url: `/certificates/${id}`, method: 'PUT', data: cmd })
}

export async function expiringCertificates(days?: number, storeId?: string): Promise<CertificateVO[]> {
  const list = await request<CertificateVO[]>({
    url: '/certificates/expiring',
    method: 'GET',
    params: { days, storeId },
  })
  return Array.isArray(list) ? list.map(normalizeCertificate) : []
}

/* ------------------------------ 档案扩展 ------------------------------ */

export async function getEmployeeProfile(empId: string): Promise<EmployeeProfileVO> {
  return normalizeProfile(await request<EmployeeProfileVO>({ url: `/employees/${empId}/profile`, method: 'GET' }))
}

export function updateEmployeeProfile(empId: string, cmd: EmployeeProfileSaveCmd): Promise<null> {
  return request<null>({ url: `/employees/${empId}/profile`, method: 'PUT', data: cmd })
}
/* ------------------------------ 薪酬与排班校验扩展 ------------------------------ */

export async function createPayroll(body: Record<string, unknown>): Promise<string> {
  return String(await request<number>({ url: '/payrolls', method: 'POST', data: body }))
}

export function payPayroll(id: string | number): Promise<null> {
  return request<null>({ url: `/payrolls/${id}:pay`, method: 'POST' })
}

export function checkEmployeeSchedule(employeeId: string | number, workDate: string): Promise<boolean> {
  return request<boolean>({ url: '/inner/employee/schedules/check', method: 'GET', params: { employeeId, workDate } })
}
