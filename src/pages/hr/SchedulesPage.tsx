import { useCallback, useEffect, useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { batchSchedules, copyWeek, listSchedules, listShifts, lockSchedule, publishSchedule } from '@/api/hr'
import type { BatchResult, ScheduleItemCmd, ScheduleStatus, ScheduleVO, ShiftVO } from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const pad = (n: number) => String(n).padStart(2, '0')
const ymd = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`

function parseYmd(s: string): Date {
  const [y, m, d] = s.split('-').map(Number)
  return new Date(y || 1970, (m || 1) - 1, d || 1)
}

function addDays(d: Date, n: number): Date {
  const x = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  x.setDate(x.getDate() + n)
  return x
}

function mondayOf(d: Date): Date {
  const x = new Date(d.getFullYear(), d.getMonth(), d.getDate())
  x.setDate(x.getDate() - ((x.getDay() + 6) % 7))
  return x
}

function eachDate(start: string, end: string): string[] {
  const out: string[] = []
  const from = parseYmd(start)
  const to = parseYmd(end)
  let guard = 0
  for (let d = new Date(from); d <= to && guard < 62; d = addDays(d, 1), guard += 1) {
    out.push(ymd(d))
  }
  return out
}

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

const WEEK_LABEL = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const STATUS_LABEL: Record<ScheduleStatus, string> = { 0: '草稿', 1: '已发布', 2: '已锁定' }
const STATUS_TAG: Record<ScheduleStatus, string> = { 0: 'tag-soft', 1: 'tag-green', 2: 'tag-amber' }

function BatchModal({
  storeId,
  employees,
  shifts,
  weekStart,
  onClose,
  onSaved,
}: {
  storeId: string
  employees: { id: string; name: string }[]
  shifts: ShiftVO[]
  weekStart: string
  onClose: () => void
  onSaved: () => void
}) {
  const showToast = useAppStore((s) => s.showToast)
  const [empIds, setEmpIds] = useState<string[]>([])
  const [startDate, setStartDate] = useState(weekStart)
  const [endDate, setEndDate] = useState(ymd(addDays(parseYmd(weekStart), 6)))
  const [shiftId, setShiftId] = useState(shifts.find((s) => s.status === 1)?.id ?? '')
  const [result, setResult] = useState<BatchResult | null>(null)
  const [saving, setSaving] = useState(false)

  const toggleEmp = (id: string) => {
    setEmpIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]))
  }

  const submit = async () => {
    if (!storeId) {
      showToast('未识别当前门店，请刷新页面后重试', true)
      return
    }
    if (!empIds.length) {
      showToast('请至少选择一名员工', true)
      return
    }
    if (!shiftId) {
      showToast('请选择班次', true)
      return
    }
    if (startDate > endDate) {
      showToast('开始日期不能晚于结束日期', true)
      return
    }
    const days = eachDate(startDate, endDate)
    if (!days.length || days.length > 31) {
      showToast('排班日期跨度需在 31 天以内', true)
      return
    }
    const items: ScheduleItemCmd[] = []
    for (const workDate of days) for (const employeeId of empIds) items.push({ employeeId, workDate, shiftId })
    setSaving(true)
    try {
      const r = await batchSchedules({ storeId, items })
      setResult(r)
      if (r.failures.length === 0) {
        showToast(`批量排班成功 ${r.successCount} 条`)
        onSaved()
      } else {
        showToast(`成功 ${r.successCount} 条，失败 ${r.failures.length} 条`, true)
        onSaved()
      }
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setSaving(false)
    }
  }

  return (
    <ModalShell onClose={onClose} width="min(760px,100%)">
      <ModalHead
        kicker="SCHEDULE · BATCH"
        title="批量排班"
        sub="为选中的员工在日期区间内逐日排同一班次；失败明细按 HR_001 / HR_002 / HR_003 返回。"
        onClose={onClose}
      />
      <div className="modal-body">
        <div className="form-block">
          <div className="form-cols">
            <div>
              <label className="field-label">开始日期 *</label>
              <input className="field" type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
            </div>
            <div>
              <label className="field-label">结束日期 *</label>
              <input className="field" type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
            </div>
            <div>
              <label className="field-label">班次 *</label>
              <select className="field" value={shiftId} onChange={(e) => setShiftId(e.target.value)}>
                <option value="">请选择班次</option>
                {shifts.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.shiftName}（{s.startTime}—{s.endTime}）
                  </option>
                ))}
              </select>
            </div>
          </div>
          <div>
            <label className="field-label">员工 *（已选 {empIds.length} 人）</label>
            <div className="tag-row" style={{ flexWrap: 'wrap', gap: 6 }}>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setEmpIds(empIds.length === employees.length ? [] : employees.map((e) => e.id))}
              >
                {empIds.length === employees.length ? '取消全选' : '全选'}
              </button>
              {employees.map((e) => (
                <button
                  key={e.id}
                  type="button"
                  className={`filter-chip ${empIds.includes(e.id) ? 'active' : ''}`}
                  onClick={() => toggleEmp(e.id)}
                >
                  {e.name}
                </button>
              ))}
            </div>
          </div>
          {result ? (
            <div>
              <label className="field-label">执行结果</label>
              <p style={{ fontSize: 11, color: 'var(--muted)' }}>
                成功 <b style={{ color: 'var(--forest)' }}>{result.successCount}</b> 条 · 失败{' '}
                <b style={{ color: result.failures.length ? 'var(--red)' : 'var(--muted)' }}>{result.failures.length}</b> 条
              </p>
              {result.failures.length ? (
                <div className="table-wrap" style={{ marginTop: 6 }}>
                  <table className="data-table dense">
                    <thead>
                      <tr>
                        <th>员工</th>
                        <th>日期</th>
                        <th>错误码</th>
                        <th>原因</th>
                      </tr>
                    </thead>
                    <tbody>
                      {result.failures.map((f, i) => (
                        <tr key={`${f.employeeId}-${f.workDate}-${i}`}>
                          <td>{employees.find((e) => e.id === f.employeeId)?.name ?? f.employeeId}</td>
                          <td>{f.workDate ?? '—'}</td>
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
          ) : null}
        </div>
      </div>
      <ModalFoot note="重复排班或班次不可用时逐条返回失败">
        <button className="btn btn-ghost" onClick={onClose} disabled={saving}>
          关闭
        </button>
        <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
          {saving ? '提交中…' : '提交排班'}
        </button>
      </ModalFoot>
    </ModalShell>
  )
}

export default function SchedulesPage() {
  const can = useAppStore((s) => s.can)
  const showToast = useAppStore((s) => s.showToast)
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

  const [weekStart, setWeekStart] = useState(() => ymd(mondayOf(new Date())))
  const [schedules, setSchedules] = useState<ScheduleVO[]>([])
  const [shifts, setShifts] = useState<ShiftVO[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [batchOpen, setBatchOpen] = useState(false)
  const [copyOpen, setCopyOpen] = useState(false)
  const [copying, setCopying] = useState(false)
  const [copyFailures, setCopyFailures] = useState<BatchResult['failures']>([])
  const [cell, setCell] = useState<ScheduleVO | null>(null)
  const [acting, setActing] = useState(false)

  const days = useMemo(
    () =>
      Array.from({ length: 7 }, (_, i) => {
        const d = addDays(parseYmd(weekStart), i)
        return { date: ymd(d), label: WEEK_LABEL[i], short: `${pad(d.getMonth() + 1)}-${pad(d.getDate())}` }
      }),
    [weekStart],
  )

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const [rows, shiftRows] = await Promise.all([
        listSchedules({ storeId: storeId || undefined, startDate: weekStart, endDate: ymd(addDays(parseYmd(weekStart), 6)) }),
        listShifts(storeId || undefined),
      ])
      setSchedules(rows)
      setShifts(shiftRows)
      setError('')
    } catch (e) {
      setError(errText(e))
    } finally {
      setLoading(false)
    }
  }, [storeId, weekStart])

  useEffect(() => {
    void load()
  }, [load])

  const grid = useMemo(() => {
    const m = new Map<string, ScheduleVO>()
    for (const s of schedules) if (s.workDate) m.set(`${s.employeeId}|${s.workDate}`, s)
    return m
  }, [schedules])

  const empRows = useMemo(() => {
    const m = new Map<string, string>()
    for (const e of employees) if (e.status === 1) m.set(e.id, e.empName)
    for (const s of schedules) if (!m.has(s.employeeId)) m.set(s.employeeId, s.empName ?? s.employeeId)
    return Array.from(m.entries()).map(([id, name]) => ({ id, name }))
  }, [employees, schedules])

  const drafts = schedules.filter((s) => s.status === 0).length
  const published = schedules.filter((s) => s.status === 1).length
  const locked = schedules.filter((s) => s.status === 2).length

  const doCopy = async () => {
    if (!storeId) {
      showToast('未识别当前门店，请刷新页面后重试', true)
      return
    }
    setCopying(true)
    try {
      const r = await copyWeek({
        storeId,
        fromWeekStart: ymd(addDays(parseYmd(weekStart), -7)),
        toWeekStart: weekStart,
      })
      setCopyFailures(r.failures)
      showToast(
        r.failures.length
          ? `已复制 ${r.successCount} 条，失败 ${r.failures.length} 条`
          : `已复制上周排班 ${r.successCount} 条`,
        r.failures.length > 0,
      )
      await load()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setCopying(false)
    }
  }

  const doAction = async (kind: 'publish' | 'lock') => {
    if (!cell) return
    setActing(true)
    try {
      if (kind === 'publish') await publishSchedule(cell.id)
      else await lockSchedule(cell.id)
      showToast(kind === 'publish' ? '已发布排班' : '已锁定排班')
      setCell(null)
      await load()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setActing(false)
    }
  }

  return (
    <section className="page active">
      <div className="page-head">
        <div>
          <p className="eyebrow">HR · SCHEDULE</p>
          <h1 className="page-title">排班。</h1>
          <p className="page-desc">
            按周给员工落班次：草稿可改，发布后员工可见，锁定后不可再改。支持批量排班与复制上周。
          </p>
        </div>
        <div className="page-actions">
          <div className="page-date">
            本周 <b>{schedules.length}</b> 条排班 · 发布 {published}
          </div>
          {can('hr:schedule') ? (
            <>
              <button className="btn btn-ghost" onClick={() => setCopyOpen(true)}>
                <Icon name="i-refresh" />
                复制上周
              </button>
              <button className="btn btn-primary" onClick={() => setBatchOpen(true)}>
                <Icon name="i-plus" />
                批量排班
              </button>
            </>
          ) : null}
        </div>
      </div>

      <div className="member-stats">
        <div className="member-stat">
          <span>本周排班</span>
          <b>
            {schedules.length}
            <small>条</small>
          </b>
        </div>
        <div className="member-stat">
          <span>草稿</span>
          <b>
            {drafts}
            <small>条</small>
          </b>
        </div>
        <div className="member-stat">
          <span>已发布</span>
          <b>
            {published}
            <small>条</small>
          </b>
        </div>
        <div className="member-stat">
          <span>已锁定</span>
          <b>
            {locked}
            <small>条</small>
          </b>
        </div>
      </div>

      <div className="filter-row">
        <div className="filter-chips">
          <button className="filter-chip" onClick={() => setWeekStart(ymd(addDays(parseYmd(weekStart), -7)))}>
            上一周
          </button>
          <button className="filter-chip active" onClick={() => setWeekStart(ymd(mondayOf(new Date())))}>
            {weekStart} 起 7 天
          </button>
          <button className="filter-chip" onClick={() => setWeekStart(ymd(addDays(parseYmd(weekStart), 7)))}>
            下一周
          </button>
        </div>
        <div className="filter-tools">
          <span style={{ fontSize: 10, color: 'var(--muted)' }}>点击单元格可发布 / 锁定排班</span>
        </div>
      </div>

      {copyFailures.length ? (
        <div className="table-wrap" style={{ marginBottom: 10 }}>
          <div className="table-foot" style={{ borderTop: 0 }}>
            <span>复制上周失败明细</span>
            <span>{copyFailures.length} 条</span>
          </div>
          <table className="data-table dense">
            <thead>
              <tr>
                <th>员工</th>
                <th>日期</th>
                <th>错误码</th>
                <th>原因</th>
              </tr>
            </thead>
            <tbody>
              {copyFailures.map((f, i) => (
                <tr key={`${f.employeeId}-${f.workDate}-${i}`}>
                  <td>{empRows.find((e) => e.id === f.employeeId)?.name ?? f.employeeId}</td>
                  <td>{f.workDate ?? '—'}</td>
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

      <div className="table-wrap">
        <table className="data-table dense" style={{ minWidth: 1100 }}>
          <thead>
            <tr>
              <th style={{ width: 140 }}>员工</th>
              {days.map((d) => (
                <th key={d.date}>
                  {d.label}
                  <span className="sub">{d.short}</span>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={8}>
                  <div className="table-empty">正在加载本周排班…</div>
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td colSpan={8}>
                  <div className="table-empty">{error}</div>
                </td>
              </tr>
            ) : empRows.length ? (
              empRows.map((e) => (
                <tr key={e.id}>
                  <td>
                    <b>{e.name}</b>
                    <span className="sub">{e.id}</span>
                  </td>
                  {days.map((d) => {
                    const s = grid.get(`${e.id}|${d.date}`)
                    return (
                      <td key={d.date}>
                        {s ? (
                          <button className="action-link" onClick={() => setCell(s)}>
                            {s.shiftName ?? s.shiftCode ?? '班次'}
                            <span className={`tag ${STATUS_TAG[s.status]}`} style={{ marginLeft: 4 }}>
                              {STATUS_LABEL[s.status]}
                            </span>
                          </button>
                        ) : (
                          <span className="status-text muted">—</span>
                        )}
                      </td>
                    )
                  })}
                </tr>
              ))
            ) : (
              <tr>
                <td colSpan={8}>
                  <div className="table-empty">本周还没有排班，试试批量排班或复制上周</div>
                </td>
              </tr>
            )}
          </tbody>
        </table>
        <div className="table-foot">
          <span>周视图 · {weekStart} 至 {days[6].date}</span>
          <span>批量失败按 HR_001 / HR_002 / HR_003 返回</span>
        </div>
      </div>

      {batchOpen ? (
        <BatchModal
          storeId={storeId}
          employees={empRows}
          shifts={shifts}
          weekStart={weekStart}
          onClose={() => setBatchOpen(false)}
          onSaved={() => void load()}
        />
      ) : null}

      {copyOpen ? (
        <ModalShell onClose={() => setCopyOpen(false)} width="min(560px,100%)">
          <ModalHead
            kicker="SCHEDULE · COPY"
            title="复制上周排班"
            sub={`把上一周（${ymd(addDays(parseYmd(weekStart), -7))} 起）的排班复制到本周（${weekStart} 起）。`}
            onClose={() => setCopyOpen(false)}
          />
          <div className="modal-body">
            <p style={{ fontSize: 11, color: 'var(--muted)' }}>
              冲突日期会逐条返回失败，不影响其余日期落位。复制结果为草稿，需再发布。
            </p>
          </div>
          <ModalFoot note="仅复制未锁定周的排班">
            <button className="btn btn-ghost" onClick={() => setCopyOpen(false)} disabled={copying}>
              取消
            </button>
            <button
              className="btn btn-primary"
              disabled={copying}
              onClick={() => {
                setCopyOpen(false)
                void doCopy()
              }}
            >
              {copying ? '复制中…' : '确认复制'}
            </button>
          </ModalFoot>
        </ModalShell>
      ) : null}

      {cell ? (
        <ModalShell onClose={() => setCell(null)} width="min(520px,100%)">
          <ModalHead
            kicker="SCHEDULE · DETAIL"
            title={`${cell.empName ?? cell.employeeId} · ${cell.workDate ?? ''}`}
            sub={`${cell.shiftName ?? ''} ${cell.startTime}—${cell.endTime}`}
            onClose={() => setCell(null)}
          />
          <div className="modal-body">
            <div className="kv-grid">
              <div className="kv">
                <span>状态</span>
                <b>
                  <span className={`tag ${STATUS_TAG[cell.status]}`}>{STATUS_LABEL[cell.status]}</span>
                </b>
              </div>
              <div className="kv">
                <span>发布时刻</span>
                <b className="mono">{cell.publishedTime ?? '未发布'}</b>
              </div>
            </div>
          </div>
          <ModalFoot note="锁定后不可再改">
            <button className="btn btn-ghost" onClick={() => setCell(null)} disabled={acting}>
              关闭
            </button>
            {can('hr:schedule') && cell.status === 0 ? (
              <button className="btn btn-primary" disabled={acting} onClick={() => void doAction('publish')}>
                发布
              </button>
            ) : null}
            {can('hr:schedule') && cell.status === 1 ? (
              <button className="btn btn-primary" disabled={acting} onClick={() => void doAction('lock')}>
                锁定
              </button>
            ) : null}
          </ModalFoot>
        </ModalShell>
      ) : null}
    </section>
  )
}