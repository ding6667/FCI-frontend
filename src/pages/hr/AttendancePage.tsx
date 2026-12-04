import { useCallback, useEffect, useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import {
  attendancePage,
  attendanceSummary,
  fixAttendance,
  importAttendance,
  patchAttendance,
} from '@/api/hr'
import type {
  ApiPage,
  AttendanceImportItem,
  AttendanceImportResult,
  AttendanceSummaryVO,
  AttendanceVO,
} from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const pad = (n: number) => String(n).padStart(2, '0')
const ymd = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
const PAGE_SIZE = 15

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

const hours = (minutes: number) => (minutes / 60).toFixed(1)

/** datetime-local 的 "yyyy-MM-ddTHH:mm" → 后端 "yyyy-MM-dd HH:mm:ss" */
function toPunchTime(v: string): string {
  if (!v) return ''
  const s = v.replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : `${s}:00`
}

function ImportModal({ onClose, onSaved }: { onClose: () => void; onSaved: () => void }) {
  const showToast = useAppStore((s) => s.showToast)
  const [text, setText] = useState('')
  const [result, setResult] = useState<AttendanceImportResult | null>(null)
  const [saving, setSaving] = useState(false)

  const submit = async () => {
    let items: AttendanceImportItem[]
    try {
      const parsed = JSON.parse(text) as AttendanceImportItem[]
      if (!Array.isArray(parsed) || !parsed.length) throw new Error('请粘贴非空的 JSON 数组')
      for (const it of parsed) {
        if (!it || !it.employeeNo || !it.punchTime) throw new Error('每条记录都需要 employeeNo 与 punchTime')
      }
      items = parsed
    } catch (e) {
      showToast(e instanceof Error ? e.message : 'JSON 格式不正确', true)
      return
    }
    setSaving(true)
    try {
      const r = await importAttendance(items)
      setResult(r)
      showToast(`导入完成：接收 ${r.accepted} 条，跳过 ${r.skipped} 条`, r.failures.length > 0)
      onSaved()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setSaving(false)
    }
  }

  return (
    <ModalShell onClose={onClose} width="min(720px,100%)">
      <ModalHead
        kicker="ATTENDANCE · IMPORT"
        title="导入打卡记录"
        sub="粘贴考勤机导出的 JSON 数组；punchTime 使用 yyyy-MM-dd HH:mm:ss。"
        onClose={onClose}
      />
      <div className="modal-body">
        <div className="form-block">
          <label className="field-label">打卡数据（JSON 数组）</label>
          <textarea
            className="field"
            style={{ height: 140, paddingTop: 8 }}
            value={text}
            onChange={(e) => setText(e.target.value)}
            placeholder={'[{"employeeNo":"1001","punchTime":"2026-11-26 08:58:00","deviceId":"D01"}]'}
          />
          {result ? (
            <p style={{ fontSize: 11, color: 'var(--muted)' }}>
              接收 <b style={{ color: 'var(--forest)' }}>{result.accepted}</b> 条 · 跳过{' '}
              <b>{result.skipped}</b> 条 · 失败 <b style={{ color: result.failures.length ? 'var(--red)' : 'var(--muted)' }}>{result.failures.length}</b> 条
            </p>
          ) : null}
          {result?.failures.length ? (
            <div className="table-wrap">
              <table className="data-table dense">
                <thead>
                  <tr>
                    <th>工号</th>
                    <th>打卡时间</th>
                    <th>错误码</th>
                    <th>原因</th>
                  </tr>
                </thead>
                <tbody>
                  {result.failures.map((f, i) => (
                    <tr key={`${f.employeeNo}-${f.punchTime}-${i}`}>
                      <td>{f.employeeNo ?? '—'}</td>
                      <td>{f.punchTime ?? '—'}</td>
                      <td>
                        <span className="num">{f.code}</span>
                      </td>
                      <td>{f.message}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : null}
        </div>
      </div>
      <ModalFoot note="重复或无法匹配的打卡会逐条返回失败">
        <button className="btn btn-ghost" onClick={onClose} disabled={saving}>
          关闭
        </button>
        <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
          {saving ? '导入中…' : '开始导入'}
        </button>
      </ModalFoot>
    </ModalShell>
  )
}

function FixModal({ record, onClose, onSaved }: { record: AttendanceVO; onClose: () => void; onSaved: () => void }) {
  const showToast = useAppStore((s) => s.showToast)
  const [form, setForm] = useState({
    shouldMinutes: String(record.shouldMinutes),
    actualMinutes: String(record.actualMinutes),
    lateMinutes: String(record.lateMinutes),
    earlyMinutes: String(record.earlyMinutes),
    overtimeMinutes: String(record.overtimeMinutes),
    absentFlag: record.absentFlag,
    remark: '',
  })
  const [saving, setSaving] = useState(false)

  const submit = async () => {
    setSaving(true)
    try {
      await fixAttendance(record.id, {
        shouldMinutes: Number(form.shouldMinutes) || 0,
        actualMinutes: Number(form.actualMinutes) || 0,
        lateMinutes: Number(form.lateMinutes) || 0,
        earlyMinutes: Number(form.earlyMinutes) || 0,
        overtimeMinutes: Number(form.overtimeMinutes) || 0,
        absentFlag: form.absentFlag,
        remark: form.remark.trim() || undefined,
      })
      showToast(`已修正 ${record.empName ?? record.empNo ?? record.employeeId} 的考勤`)
      onSaved()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setSaving(false)
    }
  }

  return (
    <ModalShell onClose={onClose} width="min(640px,100%)">
      <ModalHead
        kicker="ATTENDANCE · FIX"
        title={`修正考勤 · ${record.empName ?? record.employeeId}`}
        sub={`${record.workDate ?? ''} · 已锁定记录不可修正（HR_006）`}
        onClose={onClose}
      />
      <div className="modal-body">
        <div className="form-block">
          <div className="form-cols">
            <div>
              <label className="field-label">应出勤（分钟）</label>
              <input
                className="field"
                type="number"
                value={form.shouldMinutes}
                onChange={(e) => setForm((f) => ({ ...f, shouldMinutes: e.target.value }))}
              />
            </div>
            <div>
              <label className="field-label">实际（分钟）</label>
              <input
                className="field"
                type="number"
                value={form.actualMinutes}
                onChange={(e) => setForm((f) => ({ ...f, actualMinutes: e.target.value }))}
              />
            </div>
            <div>
              <label className="field-label">迟到（分钟）</label>
              <input
                className="field"
                type="number"
                value={form.lateMinutes}
                onChange={(e) => setForm((f) => ({ ...f, lateMinutes: e.target.value }))}
              />
            </div>
            <div>
              <label className="field-label">早退（分钟）</label>
              <input
                className="field"
                type="number"
                value={form.earlyMinutes}
                onChange={(e) => setForm((f) => ({ ...f, earlyMinutes: e.target.value }))}
              />
            </div>
            <div>
              <label className="field-label">加班（分钟）</label>
              <input
                className="field"
                type="number"
                value={form.overtimeMinutes}
                onChange={(e) => setForm((f) => ({ ...f, overtimeMinutes: e.target.value }))}
              />
            </div>
            <div>
              <label className="field-label">是否旷工</label>
              <select
                className="field"
                value={form.absentFlag}
                onChange={(e) => setForm((f) => ({ ...f, absentFlag: Number(e.target.value) === 1 ? 1 : 0 }))}
              >
                <option value={0}>否</option>
                <option value={1}>是</option>
              </select>
            </div>
          </div>
          <div>
            <label className="field-label">修正原因</label>
            <input
              className="field"
              value={form.remark}
              onChange={(e) => setForm((f) => ({ ...f, remark: e.target.value }))}
              placeholder="如：设备漏打卡，核实后排班补正"
            />
          </div>
        </div>
      </div>
      <ModalFoot note="修正会写入审计日志">
        <button className="btn btn-ghost" onClick={onClose} disabled={saving}>
          取消
        </button>
        <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
          {saving ? '保存中…' : '保存修正'}
        </button>
      </ModalFoot>
    </ModalShell>
  )
}

function PatchModal({
  employees,
  onClose,
  onSaved,
}: {
  employees: { id: string; name: string }[]
  onClose: () => void
  onSaved: () => void
}) {
  const showToast = useAppStore((s) => s.showToast)
  const [form, setForm] = useState({ employeeId: '', workDate: ymd(new Date()), punchTime: '', reason: '' })
  const [saving, setSaving] = useState(false)

  const submit = async () => {
    if (!form.employeeId) {
      showToast('请选择员工', true)
      return
    }
    if (!form.workDate || !form.punchTime) {
      showToast('请填写日期与打卡时间', true)
      return
    }
    setSaving(true)
    try {
      await patchAttendance({
        employeeId: form.employeeId,
        workDate: form.workDate,
        punchTime: toPunchTime(form.punchTime),
        reason: form.reason.trim() || undefined,
      })
      showToast('补卡已提交')
      onSaved()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setSaving(false)
    }
  }

  return (
    <ModalShell onClose={onClose} width="min(620px,100%)">
      <ModalHead
        kicker="ATTENDANCE · PATCH"
        title="补卡"
        sub="为漏打卡的员工补一条打卡记录，按班次重新核算当日考勤。"
        onClose={onClose}
      />
      <div className="modal-body">
        <div className="form-block">
          <div className="form-cols">
            <div>
              <label className="field-label">员工 *</label>
              <select
                className="field"
                value={form.employeeId}
                onChange={(e) => setForm((f) => ({ ...f, employeeId: e.target.value }))}
              >
                <option value="">请选择员工</option>
                {employees.map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="field-label">工作日期 *</label>
              <input
                className="field"
                type="date"
                value={form.workDate}
                onChange={(e) => setForm((f) => ({ ...f, workDate: e.target.value }))}
              />
            </div>
            <div>
              <label className="field-label">打卡时间 *</label>
              <input
                className="field"
                type="datetime-local"
                value={form.punchTime}
                onChange={(e) => setForm((f) => ({ ...f, punchTime: e.target.value }))}
              />
            </div>
          </div>
          <div>
            <label className="field-label">补卡原因</label>
            <input
              className="field"
              value={form.reason}
              onChange={(e) => setForm((f) => ({ ...f, reason: e.target.value }))}
              placeholder="如：外出调货返店漏打卡"
            />
          </div>
        </div>
      </div>
      <ModalFoot note="补卡按 HR_007 / HR_008 校验">
        <button className="btn btn-ghost" onClick={onClose} disabled={saving}>
          取消
        </button>
        <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
          {saving ? '提交中…' : '提交补卡'}
        </button>
      </ModalFoot>
    </ModalShell>
  )
}

export default function AttendancePage() {
  const can = useAppStore((s) => s.can)
  const myEmpId = useAppStore((s) => s.employee.id)
  const employees = useAdminStore((s) => s.employees)
  const refreshAdmin = useAdminStore((s) => s.refresh)

  useEffect(() => {
    void refreshAdmin()
  }, [refreshAdmin])

  const storeId = useMemo(() => {
    const own = employees.find((e) => e.id === myEmpId)?.storeId
    if (own) return own
    const counter = new Map<string, number>()
    for (const e of employees) if (e.storeId) counter.set(e.storeId, (counter.get(e.storeId) ?? 0) + 1)
    return Array.from(counter.entries()).sort((a, b) => b[1] - a[1])[0]?.[0] ?? ''
  }, [employees, myEmpId])

  const empOptions = useMemo(
    () => employees.filter((e) => e.status === 1).map((e) => ({ id: e.id, name: e.empName })),
    [employees],
  )

  const monthStart = () => {
    const d = new Date()
    return ymd(new Date(d.getFullYear(), d.getMonth(), 1))
  }

  const [startDate, setStartDate] = useState(monthStart)
  const [endDate, setEndDate] = useState(() => ymd(new Date()))
  const [empFilter, setEmpFilter] = useState('')
  const [absentOnly, setAbsentOnly] = useState(false)
  const [page, setPage] = useState(1)
  const [data, setData] = useState<ApiPage<AttendanceVO>>({
    records: [],
    total: 0,
    size: PAGE_SIZE,
    current: 1,
    pages: 0,
  })
  const [summary, setSummary] = useState<AttendanceSummaryVO | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [importOpen, setImportOpen] = useState(false)
  const [fixing, setFixing] = useState<AttendanceVO | null>(null)
  const [patchOpen, setPatchOpen] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const [pageData, sum] = await Promise.all([
        attendancePage({
          storeId: storeId || undefined,
          employeeId: empFilter || undefined,
          startDate,
          endDate,
          absentFlag: absentOnly ? 1 : undefined,
          current: page,
          size: PAGE_SIZE,
        }),
        attendanceSummary({
          storeId: storeId || undefined,
          employeeId: empFilter || undefined,
          startDate,
          endDate,
        }),
      ])
      setData(pageData)
      setSummary(sum)
      setError('')
    } catch (e) {
      setError(errText(e))
    } finally {
      setLoading(false)
    }
  }, [storeId, empFilter, startDate, endDate, absentOnly, page])

  useEffect(() => {
    void load()
  }, [load])

  const total = Number(data.total) || 0
  const pages = Math.max(1, Number(data.pages) || 1)

  return (
    <section className="page active">
      <div className="page-head">
        <div>
          <p className="eyebrow">HR · ATTENDANCE</p>
          <h1 className="page-title">考勤。</h1>
          <p className="page-desc">
            按日汇总应出勤与实际出勤：迟到、早退、旷工、加班逐项核算，支持导入原始打卡与人工修正。
          </p>
        </div>
        <div className="page-actions">
          <div className="page-date">
            区间 <b>{startDate}</b> 至 {endDate}
          </div>
          {can('hr:attendance') ? (
            <>
              <button className="btn btn-ghost" onClick={() => setPatchOpen(true)}>
                <Icon name="i-clock" />
                补卡
              </button>
              <button className="btn btn-primary" onClick={() => setImportOpen(true)}>
                <Icon name="i-plus" />
                导入打卡
              </button>
            </>
          ) : null}
        </div>
      </div>

      <div className="member-stats">
        <div className="member-stat">
          <span>出勤率</span>
          <b>
            {summary ? (summary.attendanceRate * 100).toFixed(1) : '—'}
            <small>%</small>
          </b>
        </div>
        <div className="member-stat">
          <span>总工时</span>
          <b>
            {summary ? hours(summary.totalMinutes) : '—'}
            <small>小时</small>
          </b>
        </div>
        <div className="member-stat">
          <span>加班</span>
          <b>
            {summary ? hours(summary.overtimeMinutes) : '—'}
            <small>小时</small>
          </b>
        </div>
        <div className="member-stat">
          <span>迟到 / 旷工</span>
          <b>
            {summary ? `${summary.lateCount} / ${summary.absentCount}` : '—'}
            <small>次</small>
          </b>
        </div>
      </div>

      <div className="filter-row">
        <div className="filter-chips">
          <button
            className={`filter-chip ${absentOnly ? '' : 'active'}`}
            onClick={() => {
              setAbsentOnly(false)
              setPage(1)
            }}
          >
            全部记录
          </button>
          <button
            className={`filter-chip ${absentOnly ? 'active' : ''}`}
            onClick={() => {
              setAbsentOnly(true)
              setPage(1)
            }}
          >
            仅旷工
          </button>
        </div>
        <div className="filter-tools">
          <input
            className="field"
            type="date"
            style={{ width: 140, height: 34 }}
            value={startDate}
            onChange={(e) => {
              setStartDate(e.target.value)
              setPage(1)
            }}
          />
          <span style={{ fontSize: 10, color: 'var(--muted)' }}>至</span>
          <input
            className="field"
            type="date"
            style={{ width: 140, height: 34 }}
            value={endDate}
            onChange={(e) => {
              setEndDate(e.target.value)
              setPage(1)
            }}
          />
          <select
            className="field"
            style={{ width: 150, height: 34 }}
            value={empFilter}
            onChange={(e) => {
              setEmpFilter(e.target.value)
              setPage(1)
            }}
          >
            <option value="">全部员工</option>
            {empOptions.map((e) => (
              <option key={e.id} value={e.id}>
                {e.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="table-wrap">
        <table className="data-table dense" style={{ minWidth: 1060 }}>
          <thead>
            <tr>
              <th>员工</th>
              <th>日期</th>
              <th>应出勤</th>
              <th>实际</th>
              <th>迟到 / 早退</th>
              <th>加班</th>
              <th>状态</th>
              <th>来源</th>
              <th style={{ textAlign: 'right' }}>操作</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={9}>
                  <div className="table-empty">正在加载考勤…</div>
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td colSpan={9}>
                  <div className="table-empty">{error}</div>
                </td>
              </tr>
            ) : data.records.length ? (
              data.records.map((a) => (
                <tr key={a.id}>
                  <td>
                    <b>{a.empName ?? a.employeeId}</b>
                    <span className="sub">{a.empNo ?? ''}</span>
                  </td>
                  <td>
                    <span className="num">{a.workDate ?? '—'}</span>
                  </td>
                  <td>
                    <span className="num">{a.shouldMinutes}</span>
                    <span className="sub">分钟</span>
                  </td>
                  <td>
                    <span className="num">{a.actualMinutes}</span>
                    <span className="sub">分钟</span>
                  </td>
                  <td>
                    <span className="num">{a.lateMinutes}</span>
                    <span className="sub">/ {a.earlyMinutes} 分钟</span>
                  </td>
                  <td>
                    <span className="num">{a.overtimeMinutes}</span>
                    <span className="sub">分钟</span>
                  </td>
                  <td>
                    <div className="tag-row">
                      {a.absentFlag === 1 ? <span className="tag tag-red">旷工</span> : null}
                      {a.lateMinutes > 0 ? <span className="tag tag-amber">迟到</span> : null}
                      {a.earlyMinutes > 0 ? <span className="tag tag-orange">早退</span> : null}
                      {a.lockedFlag === 1 ? <span className="tag tag-soft">已锁定</span> : null}
                      {a.absentFlag === 0 && a.lateMinutes === 0 && a.earlyMinutes === 0 && a.lockedFlag === 0 ? (
                        <span className="tag tag-green">正常</span>
                      ) : null}
                    </div>
                  </td>
                  <td>
                    <span className="num">{a.source}</span>
                  </td>
                  <td>
                    <div className="row-actions">
                      {can('hr:attendance') && a.lockedFlag === 0 ? (
                        <button className="action-link" onClick={() => setFixing(a)}>
                          修正
                        </button>
                      ) : (
                        <span className="status-text muted">—</span>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            ) : (
              <tr>
                <td colSpan={9}>
                  <div className="table-empty">该区间没有考勤记录</div>
                </td>
              </tr>
            )}
          </tbody>
        </table>
        <div className="pager">
          <span>
            共 <b style={{ color: 'var(--ink-soft)' }}>{total}</b> 条 · 第 {page}/{pages} 页
          </span>
          <div className="pager-btns">
            <button onClick={() => setPage(page - 1)} disabled={page <= 1}>
              上一页
            </button>
            <button className="on">{page}</button>
            <button onClick={() => setPage(page + 1)} disabled={page >= pages}>
              下一页
            </button>
          </div>
        </div>
      </div>

      {importOpen ? (
        <ImportModal
          onClose={() => setImportOpen(false)}
          onSaved={() => {
            void load()
          }}
        />
      ) : null}

      {fixing ? (
        <FixModal
          record={fixing}
          onClose={() => setFixing(null)}
          onSaved={() => {
            setFixing(null)
            void load()
          }}
        />
      ) : null}

      {patchOpen ? (
        <PatchModal
          employees={empOptions}
          onClose={() => setPatchOpen(false)}
          onSaved={() => {
            setPatchOpen(false)
            void load()
          }}
        />
      ) : null}
    </section>
  )
}