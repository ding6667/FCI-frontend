import { useCallback, useEffect, useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { cancelLeave, leaveBalance, leavePage, submitLeave } from '@/api/hr'
import type { ApiPage, LeaveBalanceVO, LeaveStatus, LeaveType, LeaveVO } from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const PAGE_SIZE = 10

const LEAVE_TYPE_LABEL: Record<LeaveType, string> = {
  ANNUAL: '年假',
  SICK: '病假',
  PERSONAL: '事假',
  MARRIAGE: '婚假',
  FUNERAL: '丧假',
  MATERNITY: '产假',
  COMPENSATORY: '调休',
}

const LEAVE_STATUS: { value: LeaveStatus; label: string; tag: string }[] = [
  { value: 0, label: '待审', tag: 'tag-amber' },
  { value: 1, label: '通过', tag: 'tag-green' },
  { value: 2, label: '驳回', tag: 'tag-red' },
  { value: 3, label: '撤销', tag: 'tag-soft' },
]

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

/** datetime-local 的 "yyyy-MM-ddTHH:mm" → 后端 "yyyy-MM-dd HH:mm:ss" */
function toDbTime(v: string): string {
  if (!v) return ''
  const s = v.replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : `${s}:00`
}



function SubmitModal({
  employees,
  onClose,
  onSaved,
}: {
  employees: { id: string; name: string }[]
  onClose: () => void
  onSaved: () => void
}) {
  const showToast = useAppStore((s) => s.showToast)
  const [form, setForm] = useState({
    employeeId: '',
    leaveType: 'ANNUAL' as LeaveType,
    startTime: '',
    endTime: '',
    reason: '',
    attachment: '',
  })
  const [saving, setSaving] = useState(false)

  const submit = async () => {
    if (!form.startTime || !form.endTime) {
      showToast('请填写请假开始与结束时间', true)
      return
    }
    if (toDbTime(form.startTime) > toDbTime(form.endTime)) {
      showToast('开始时间不能晚于结束时间', true)
      return
    }
    setSaving(true)
    try {
      const r = await submitLeave({
        employeeId: form.employeeId || undefined,
        leaveType: form.leaveType,
        startTime: toDbTime(form.startTime),
        endTime: toDbTime(form.endTime),
        reason: form.reason.trim() || undefined,
        attachment: form.attachment.trim() || undefined,
      })
      showToast(`请假已提交，审批单号 ${r.approvalNo}`)
      onSaved()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setSaving(false)
    }
  }

  return (
    <ModalShell onClose={onClose} width="min(680px,100%)">
      <ModalHead
        kicker="LEAVE · SUBMIT"
        title="提交请假"
        sub="不选员工即为本人提交；提交后进入审批中心，审批通过才计入排班与考勤。"
        onClose={onClose}
      />
      <div className="modal-body">
        <div className="form-block">
          <div className="form-cols">
            <div>
              <label className="field-label">员工</label>
              <select
                className="field"
                value={form.employeeId}
                onChange={(e) => setForm((f) => ({ ...f, employeeId: e.target.value }))}
              >
                <option value="">本人</option>
                {employees.map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="field-label">假种 *</label>
              <select
                className="field"
                value={form.leaveType}
                onChange={(e) => setForm((f) => ({ ...f, leaveType: e.target.value as LeaveType }))}
              >
                {(Object.keys(LEAVE_TYPE_LABEL) as LeaveType[]).map((k) => (
                  <option key={k} value={k}>
                    {LEAVE_TYPE_LABEL[k]}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="field-label">开始时间 *</label>
              <input
                className="field"
                type="datetime-local"
                value={form.startTime}
                onChange={(e) => setForm((f) => ({ ...f, startTime: e.target.value }))}
              />
            </div>
            <div>
              <label className="field-label">结束时间 *</label>
              <input
                className="field"
                type="datetime-local"
                value={form.endTime}
                onChange={(e) => setForm((f) => ({ ...f, endTime: e.target.value }))}
              />
            </div>
          </div>
          <div>
            <label className="field-label">事由</label>
            <input
              className="field"
              value={form.reason}
              onChange={(e) => setForm((f) => ({ ...f, reason: e.target.value }))}
              placeholder="如：家中老人住院陪护"
            />
          </div>
          <div>
            <label className="field-label">附件（凭证 URL / 编号）</label>
            <input
              className="field"
              value={form.attachment}
              onChange={(e) => setForm((f) => ({ ...f, attachment: e.target.value }))}
              placeholder="诊断证明 / 结婚证扫描件"
            />
          </div>
        </div>
      </div>
      <ModalFoot note="余额不足返回 HR_005，类型与时段冲突返回 HR_004">
        <button className="btn btn-ghost" onClick={onClose} disabled={saving}>
          取消
        </button>
        <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
          {saving ? '提交中…' : '提交请假'}
        </button>
      </ModalFoot>
    </ModalShell>
  )
}

type SegKey = '全部' | '待审' | '通过' | '驳回' | '撤销'

const SEGS: { key: SegKey; value: LeaveStatus | null }[] = [
  { key: '全部', value: null },
  { key: '待审', value: 0 },
  { key: '通过', value: 1 },
  { key: '驳回', value: 2 },
  { key: '撤销', value: 3 },
]

export default function LeavesPage() {
  const can = useAppStore((s) => s.can)
  const showToast = useAppStore((s) => s.showToast)

  const employees = useAdminStore((s) => s.employees)
  const refreshAdmin = useAdminStore((s) => s.refresh)

  useEffect(() => {
    void refreshAdmin()
  }, [refreshAdmin])

  const empOptions = useMemo(
    () => employees.filter((e) => e.status === 1).map((e) => ({ id: e.id, name: e.empName })),
    [employees],
  )

  const [seg, setSeg] = useState<SegKey>('全部')
  const [empFilter, setEmpFilter] = useState('')
  const [page, setPage] = useState(1)
  const [data, setData] = useState<ApiPage<LeaveVO>>({ records: [], total: 0, size: PAGE_SIZE, current: 1, pages: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [submitOpen, setSubmitOpen] = useState(false)
  const [canceling, setCanceling] = useState<LeaveVO | null>(null)
  const [busy, setBusy] = useState(false)

  const [balEmp, setBalEmp] = useState('')
  const [balYear, setBalYear] = useState(String(new Date().getFullYear()))
  const [balances, setBalances] = useState<LeaveBalanceVO[]>([])

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const res = await leavePage({
        employeeId: empFilter || undefined,
        status: SEGS.find((s) => s.key === seg)?.value ?? undefined,
        current: page,
        size: PAGE_SIZE,
      })
      setData(res)
      setError('')
    } catch (e) {
      setError(errText(e))
    } finally {
      setLoading(false)
    }
  }, [empFilter, seg, page])

  useEffect(() => {
    void load()
  }, [load])

  const loadBalance = useCallback(async () => {
    try {
      setBalances(await leaveBalance(balEmp || undefined, Number(balYear) || undefined))
    } catch (e) {
      showToast(errText(e), true)
    }
  }, [balEmp, balYear, showToast])

  useEffect(() => {
    void loadBalance()
  }, [loadBalance])

  const doCancel = async () => {
    if (!canceling) return
    setBusy(true)
    try {
      await cancelLeave(canceling.id)
      showToast('请假已撤销')
      setCanceling(null)
      await load()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setBusy(false)
    }
  }

  const total = Number(data.total) || 0
  const pages = Math.max(1, Number(data.pages) || 1)
  const pending = data.records.filter((l) => l.status === 0).length
  const passed = data.records.filter((l) => l.status === 1).length
  const rejected = data.records.filter((l) => l.status === 2).length
  const totalHours = data.records.reduce((sum, l) => sum + l.durationHours, 0)

  return (
    <section className="page active">
      <div className="page-head">
        <div>
          <p className="eyebrow">HR · LEAVE</p>
          <h1 className="page-title">请假。</h1>
          <p className="page-desc">
            请假走审批：待审期间可撤销，审批通过后写入排班与考勤。余额按假种与年度核算。
          </p>
        </div>
        <div className="page-actions">
          <div className="page-date">
            本页待审 <b>{pending}</b> 笔
          </div>
          {can('hr:leave') ? (
            <button className="btn btn-primary" onClick={() => setSubmitOpen(true)}>
              <Icon name="i-plus" />
              提交请假
            </button>
          ) : null}
        </div>
      </div>

      <div className="member-stats">
        <div className="member-stat">
          <span>待审</span>
          <b>
            {pending}
            <small>笔</small>
          </b>
        </div>
        <div className="member-stat">
          <span>已通过</span>
          <b>
            {passed}
            <small>笔</small>
          </b>
        </div>
        <div className="member-stat">
          <span>已驳回</span>
          <b>
            {rejected}
            <small>笔</small>
          </b>
        </div>
        <div className="member-stat">
          <span>本页请假时长</span>
          <b>
            {totalHours.toFixed(1)}
            <small>小时</small>
          </b>
        </div>
      </div>

      <div className="filter-row">
        <div className="seg">
          {SEGS.map((s) => (
            <button
              key={s.key}
              className={seg === s.key ? 'on' : ''}
              onClick={() => {
                setSeg(s.key)
                setPage(1)
              }}
            >
              {s.key}
            </button>
          ))}
        </div>
        <div className="filter-tools">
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
        <table className="data-table dense" style={{ minWidth: 1080 }}>
          <thead>
            <tr>
              <th>员工</th>
              <th>假种</th>
              <th>起止</th>
              <th>时长</th>
              <th>事由</th>
              <th>审批单号</th>
              <th>状态</th>
              <th>提交时间</th>
              <th style={{ textAlign: 'right' }}>操作</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={9}>
                  <div className="table-empty">正在加载请假记录…</div>
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td colSpan={9}>
                  <div className="table-empty">{error}</div>
                </td>
              </tr>
            ) : data.records.length ? (
              data.records.map((l) => {
                const st = LEAVE_STATUS.find((s) => s.value === l.status)
                return (
                  <tr key={l.id}>
                    <td>
                      <b>{l.empName ?? l.employeeId}</b>
                    </td>
                    <td>{LEAVE_TYPE_LABEL[l.leaveType]}</td>
                    <td>
                      <span className="num">{l.startTime ?? '—'}</span>
                      <span className="sub">{l.endTime ?? '—'}</span>
                    </td>
                    <td>
                      <span className="num">{l.durationHours.toFixed(1)}</span>
                      <span className="sub">小时</span>
                    </td>
                    <td style={{ maxWidth: 220 }}>
                      <span style={{ fontSize: 10, color: 'var(--muted)' }}>{l.reason ?? '—'}</span>
                    </td>
                    <td>
                      <span className="num">{l.approvalNo ?? '—'}</span>
                    </td>
                    <td>
                      <span className={`tag ${st?.tag ?? 'tag-soft'}`}>{st?.label ?? l.status}</span>
                    </td>
                    <td>
                      <span className="num" style={{ fontSize: 9.5 }}>
                        {l.createTime ?? '—'}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        {can('hr:leave') && (l.status === 0 || l.status === 1) ? (
                          <button className="action-link red" onClick={() => setCanceling(l)}>
                            撤销
                          </button>
                        ) : (
                          <span className="status-text muted">—</span>
                        )}
                      </div>
                    </td>
                  </tr>
                )
              })
            ) : (
              <tr>
                <td colSpan={9}>
                  <div className="table-empty">没有匹配的请假记录</div>
                </td>
              </tr>
            )}
          </tbody>
        </table>
        <div className="pager">
          <span>
            共 <b style={{ color: 'var(--ink-soft)' }}>{total}</b> 笔 · 第 {page}/{pages} 页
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

      <div className="table-wrap" style={{ marginTop: 12 }}>
        <div className="filter-row" style={{ borderTop: 0 }}>
          <div className="filter-chips">
            <span style={{ fontSize: 11, color: 'var(--ink-soft)', fontWeight: 600 }}>请假余额</span>
          </div>
          <div className="filter-tools">
            <select
              className="field"
              style={{ width: 150, height: 34 }}
              value={balEmp}
              onChange={(e) => setBalEmp(e.target.value)}
            >
              <option value="">本人</option>
              {empOptions.map((e) => (
                <option key={e.id} value={e.id}>
                  {e.name}
                </option>
              ))}
            </select>
            <input
              className="field"
              style={{ width: 90, height: 34 }}
              type="number"
              value={balYear}
              onChange={(e) => setBalYear(e.target.value)}
            />
            <button className="btn btn-ghost" onClick={() => void loadBalance()}>
              <Icon name="i-refresh" />
              查询
            </button>
          </div>
        </div>
        <table className="data-table dense">
          <thead>
            <tr>
              <th>假种</th>
              <th>年度</th>
              <th>总额度</th>
              <th>已用</th>
              <th>剩余</th>
            </tr>
          </thead>
          <tbody>
            {balances.length ? (
              balances.map((b) => (
                <tr key={b.id}>
                  <td>{LEAVE_TYPE_LABEL[b.leaveType]}</td>
                  <td>
                    <span className="num">{b.year}</span>
                  </td>
                  <td>
                    <span className="num">{b.totalHours}</span>
                    <span className="sub">小时</span>
                  </td>
                  <td>
                    <span className="num">{b.usedHours}</span>
                    <span className="sub">小时</span>
                  </td>
                  <td>
                    <span className="num" style={b.availableHours <= 0 ? { color: 'var(--red)' } : undefined}>
                      {b.availableHours}
                    </span>
                    <span className="sub">小时</span>
                  </td>
                </tr>
              ))
            ) : (
              <tr>
                <td colSpan={5}>
                  <div className="table-empty">该员工本年度没有请假余额记录</div>
                </td>
              </tr>
            )}
          </tbody>
        </table>
        <div className="table-foot">
          <span>余额不足提交请假会返回 HR_005</span>
          <span>撤销仅对待审与已通过记录可用</span>
        </div>
      </div>

      {submitOpen ? (
        <SubmitModal
          employees={empOptions}
          onClose={() => setSubmitOpen(false)}
          onSaved={() => {
            setSubmitOpen(false)
            void load()
            void loadBalance()
          }}
        />
      ) : null}

      {canceling ? (
        <ModalShell onClose={() => setCanceling(null)} width="min(520px,100%)">
          <ModalHead
            kicker="LEAVE · CANCEL"
            title={`撤销请假 · ${canceling.empName ?? canceling.employeeId}`}
            sub={`${LEAVE_TYPE_LABEL[canceling.leaveType]} ${canceling.startTime ?? ''} 起，共 ${canceling.durationHours} 小时。`}
            onClose={() => setCanceling(null)}
          />
          <div className="modal-body">
            <p style={{ fontSize: 11, color: 'var(--muted)' }}>
              撤销后审批单同步关闭；已通过且已排入考勤的时段需要考勤修正。
            </p>
          </div>
          <ModalFoot note="状态不允许撤销时返回 HR_004">
            <button className="btn btn-ghost" onClick={() => setCanceling(null)} disabled={busy}>
              取消
            </button>
            <button className="btn btn-danger" onClick={() => void doCancel()} disabled={busy}>
              {busy ? '撤销中…' : '确认撤销'}
            </button>
          </ModalFoot>
        </ModalShell>
      ) : null}
    </section>
  )
}