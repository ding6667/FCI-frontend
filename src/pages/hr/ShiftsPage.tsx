import { useCallback, useEffect, useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { createShift, deleteShift, listShifts, updateShift } from '@/api/hr'
import type { ShiftSaveCmd, ShiftVO } from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

interface ShiftFormState {
  shiftCode: string
  shiftName: string
  startTime: string
  endTime: string
  breakMinutes: string
  crossDay: 0 | 1
  remark: string
}

function formOf(shift?: ShiftVO): ShiftFormState {
  if (!shift) {
    return { shiftCode: '', shiftName: '', startTime: '09:00', endTime: '18:00', breakMinutes: '60', crossDay: 0, remark: '' }
  }
  return {
    shiftCode: shift.shiftCode,
    shiftName: shift.shiftName,
    startTime: shift.startTime,
    endTime: shift.endTime,
    breakMinutes: String(shift.breakMinutes),
    crossDay: shift.crossDay,
    remark: shift.remark ?? '',
  }
}

function ShiftFormModal({
  storeId,
  shift,
  onClose,
  onSaved,
}: {
  storeId: string
  shift?: ShiftVO
  onClose: () => void
  onSaved: () => void
}) {
  const showToast = useAppStore((s) => s.showToast)
  const [form, setForm] = useState<ShiftFormState>(() => formOf(shift))
  const [err, setErr] = useState<Record<string, string>>({})
  const [saving, setSaving] = useState(false)

  const set = <K extends keyof ShiftFormState>(k: K, v: ShiftFormState[K]) => {
    setForm((f) => ({ ...f, [k]: v }) as ShiftFormState)
    setErr((e) => ({ ...e, [k]: '' }))
  }

  const submit = async () => {
    const next: Record<string, string> = {}
    if (!form.shiftCode.trim()) next.shiftCode = '请填写班次编码'
    if (!form.shiftName.trim()) next.shiftName = '请填写班次名称'
    if (!form.startTime) next.startTime = '请选择上班时间'
    if (!form.endTime) next.endTime = '请选择下班时间'
    if (!storeId) next.form = '未识别当前门店，请刷新页面后重试'
    if (Object.keys(next).length) {
      setErr(next)
      return
    }
    setSaving(true)
    try {
      const cmd: ShiftSaveCmd = {
        storeId,
        shiftCode: form.shiftCode.trim(),
        shiftName: form.shiftName.trim(),
        startTime: form.startTime,
        endTime: form.endTime,
        breakMinutes: Number(form.breakMinutes) || 0,
        crossDay: form.crossDay,
        remark: form.remark.trim() || undefined,
      }
      if (shift) await updateShift(shift.id, cmd)
      else await createShift(cmd)
      showToast(shift ? `已更新班次「${cmd.shiftName}」` : `已新增班次「${cmd.shiftName}」`)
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
        kicker={shift ? 'SHIFT · UPDATE' : 'SHIFT · CREATE'}
        title={shift ? `编辑班次 · ${shift.shiftName}` : '新增班次'}
        sub="班次是排班与考勤的基准；停用只影响后续排班，历史排班仍按原班次核算。"
        onClose={onClose}
      />
      <div className="modal-body">
        <div className="form-block">
          <div className="form-cols">
            <div>
              <label className="field-label">班次编码 *</label>
              <input
                className="field"
                value={form.shiftCode}
                onChange={(e) => set('shiftCode', e.target.value)}
                placeholder="A"
              />
              <span className="field-err">{err.shiftCode}</span>
            </div>
            <div>
              <label className="field-label">班次名称 *</label>
              <input
                className="field"
                value={form.shiftName}
                onChange={(e) => set('shiftName', e.target.value)}
                placeholder="早班"
              />
              <span className="field-err">{err.shiftName}</span>
            </div>
            <div>
              <label className="field-label">上班时间 *</label>
              <input
                className="field"
                type="time"
                value={form.startTime}
                onChange={(e) => set('startTime', e.target.value)}
              />
              <span className="field-err">{err.startTime}</span>
            </div>
            <div>
              <label className="field-label">下班时间 *</label>
              <input
                className="field"
                type="time"
                value={form.endTime}
                onChange={(e) => set('endTime', e.target.value)}
              />
              <span className="field-err">{err.endTime}</span>
            </div>
            <div>
              <label className="field-label">休息时长（分钟）</label>
              <input
                className="field"
                type="number"
                min={0}
                value={form.breakMinutes}
                onChange={(e) => set('breakMinutes', e.target.value)}
              />
            </div>
            <div>
              <label className="field-label">是否跨天</label>
              <select
                className="field"
                value={form.crossDay}
                onChange={(e) => set('crossDay', Number(e.target.value) === 1 ? 1 : 0)}
              >
                <option value={0}>当日结束</option>
                <option value={1}>跨天（如 22:00 — 次日 06:00）</option>
              </select>
            </div>
          </div>
          <div>
            <label className="field-label">备注</label>
            <input
              className="field"
              value={form.remark}
              onChange={(e) => set('remark', e.target.value)}
              placeholder="如：开店班 / 闭店班"
            />
          </div>
          <span className="field-err">{err.form}</span>
        </div>
      </div>
      <ModalFoot note="保存后立即生效，可被排班引用">
        <button className="btn btn-ghost" onClick={onClose} disabled={saving}>
          取消
        </button>
        <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
          {saving ? '保存中…' : '保存班次'}
        </button>
      </ModalFoot>
    </ModalShell>
  )
}

type StatusKey = '全部' | '启用' | '停用'

const STATUS_FILTERS: { key: StatusKey; value: number | null }[] = [
  { key: '全部', value: null },
  { key: '启用', value: 1 },
  { key: '停用', value: 0 },
]

export default function ShiftsPage() {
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

  const [list, setList] = useState<ShiftVO[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [status, setStatus] = useState<StatusKey>('全部')
  const [keyword, setKeyword] = useState('')
  const [formOpen, setFormOpen] = useState<{ shift?: ShiftVO } | null>(null)
  const [removing, setRemoving] = useState<ShiftVO | null>(null)
  const [deleting, setDeleting] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setList(await listShifts(storeId || undefined))
      setError('')
    } catch (e) {
      setError(errText(e))
    } finally {
      setLoading(false)
    }
  }, [storeId])

  useEffect(() => {
    void load()
  }, [load])

  const active = STATUS_FILTERS.find((f) => f.key === status)?.value ?? null
  const kw = keyword.trim().toLowerCase()
  const rows = list.filter((s) => {
    const statusOK = active === null || s.status === active
    const kwOK = !kw || s.shiftName.toLowerCase().includes(kw) || s.shiftCode.toLowerCase().includes(kw)
    return statusOK && kwOK
  })

  const enabled = list.filter((s) => s.status === 1).length
  const crossDay = list.filter((s) => s.crossDay === 1).length

  const doDelete = async () => {
    if (!removing) return
    setDeleting(true)
    try {
      await deleteShift(removing.id)
      showToast(`已删除班次「${removing.shiftName}」`)
      setRemoving(null)
      await load()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setDeleting(false)
    }
  }

  return (
    <section className="page active">
      <div className="page-head">
        <div>
          <p className="eyebrow">HR · SHIFT</p>
          <h1 className="page-title">班次。</h1>
          <p className="page-desc">
            班次定义了上班区间与休息时长，排班按班次落位，考勤按班次核算应出勤。停用前请确认不再新排。
          </p>
        </div>
        <div className="page-actions">
          <div className="page-date">
            启用 <b>{enabled}</b> / {list.length} 个班次
          </div>
          {can('hr:shift') ? (
            <button className="btn btn-primary" onClick={() => setFormOpen({})}>
              <Icon name="i-plus" />
              新增班次
            </button>
          ) : null}
        </div>
      </div>

      <div className="member-stats">
        <div className="member-stat">
          <span>班次总数</span>
          <b>
            {list.length}
            <small>个</small>
          </b>
        </div>
        <div className="member-stat">
          <span>启用中</span>
          <b>
            {enabled}
            <small>个</small>
          </b>
        </div>
        <div className="member-stat">
          <span>已停用</span>
          <b>
            {list.length - enabled}
            <small>个</small>
          </b>
        </div>
        <div className="member-stat">
          <span>跨天班次</span>
          <b>
            {crossDay}
            <small>个</small>
          </b>
        </div>
      </div>

      <div className="filter-row">
        <div className="filter-chips">
          {STATUS_FILTERS.map((f) => (
            <button
              key={f.key}
              className={`filter-chip ${status === f.key ? 'active' : ''}`}
              onClick={() => setStatus(f.key)}
            >
              {f.key}
              <span>{f.value === null ? list.length : list.filter((s) => s.status === f.value).length}</span>
            </button>
          ))}
        </div>
        <div className="filter-tools">
          <div className="search-field" style={{ width: 240 }}>
            <Icon name="i-search" />
            <input
              className="field"
              style={{ height: 34 }}
              placeholder="搜索班次名称 / 编码"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
            />
          </div>
        </div>
      </div>

      <div className="table-wrap">
        <table className="data-table dense" style={{ minWidth: 940 }}>
          <thead>
            <tr>
              <th>班次</th>
              <th>时间区间</th>
              <th>休息</th>
              <th>状态</th>
              <th>备注</th>
              <th style={{ textAlign: 'right' }}>操作</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={6}>
                  <div className="table-empty">正在加载班次…</div>
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td colSpan={6}>
                  <div className="table-empty">{error}</div>
                </td>
              </tr>
            ) : rows.length ? (
              rows.map((s) => (
                <tr key={s.id}>
                  <td>
                    <b>{s.shiftName}</b>
                    <span className="sub">{s.shiftCode}</span>
                  </td>
                  <td>
                    <span className="num">
                      {s.startTime} — {s.endTime}
                    </span>
                    {s.crossDay === 1 ? (
                      <span className="tag tag-amber" style={{ marginLeft: 6 }}>
                        跨天
                      </span>
                    ) : null}
                  </td>
                  <td>
                    <span className="num">{s.breakMinutes}</span>
                    <span className="sub">分钟</span>
                  </td>
                  <td>
                    <span className={`tag ${s.status === 1 ? 'tag-green' : 'tag-soft'}`}>
                      {s.status === 1 ? '启用' : '停用'}
                    </span>
                  </td>
                  <td style={{ maxWidth: 240 }}>
                    <span style={{ fontSize: 10, color: 'var(--muted)' }}>{s.remark ?? '—'}</span>
                  </td>
                  <td>
                    <div className="row-actions">
                      {can('hr:shift') ? (
                        <button className="action-link" onClick={() => setFormOpen({ shift: s })}>
                          编辑
                        </button>
                      ) : null}
                      {can('hr:shift') ? (
                        <button className="action-link red" onClick={() => setRemoving(s)}>
                          删除
                        </button>
                      ) : null}
                    </div>
                  </td>
                </tr>
              ))
            ) : (
              <tr>
                <td colSpan={6}>
                  <div className="table-empty">没有匹配的班次，换个筛选条件试试</div>
                </td>
              </tr>
            )}
          </tbody>
        </table>
        <div className="table-foot">
          <span>共 {rows.length} 个班次 · 变更全部写入审计日志</span>
          <span>删除已被排班引用的班次会返回 HR_009</span>
        </div>
      </div>

      {formOpen ? (
        <ShiftFormModal
          storeId={storeId}
          shift={formOpen.shift}
          onClose={() => setFormOpen(null)}
          onSaved={() => {
            setFormOpen(null)
            void load()
          }}
        />
      ) : null}

      {removing ? (
        <ModalShell onClose={() => setRemoving(null)} width="min(520px,100%)">
          <ModalHead
            kicker="SHIFT · DELETE"
            title={`删除班次 · ${removing.shiftName}`}
            sub="已被排班引用的班次不能删除，请先调整或停用。"
            onClose={() => setRemoving(null)}
          />
          <div className="modal-body">
            <p style={{ fontSize: 11, color: 'var(--muted)' }}>
              删除后该班次不再出现在排班候选里；历史排班记录保留。
            </p>
          </div>
          <ModalFoot note="引用中删除会返回 HR_009">
            <button className="btn btn-ghost" onClick={() => setRemoving(null)} disabled={deleting}>
              取消
            </button>
            <button className="btn btn-danger" onClick={() => void doDelete()} disabled={deleting}>
              {deleting ? '删除中…' : '确认删除'}
            </button>
          </ModalFoot>
        </ModalShell>
      ) : null}
    </section>
  )
}