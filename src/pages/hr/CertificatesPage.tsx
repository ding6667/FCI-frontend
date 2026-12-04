import { useCallback, useEffect, useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { createCertificate, expiringCertificates, listCertificates, updateCertificate } from '@/api/hr'
import type { CertType, CertificateSaveCmd, CertificateVO } from '@/api/types'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const CERT_TYPE_LABEL: Record<CertType, string> = {
  HEALTH: '健康证',
  ONBOARD: '入职材料',
  TRAINING: '培训证书',
  OTHER: '其他',
}

const EXPIRY_FILTERS: { days: number; label: string }[] = [
  { days: 0, label: '全部台账' },
  { days: 30, label: '30 天内到期' },
  { days: 15, label: '15 天内到期' },
  { days: 7, label: '7 天内到期' },
]

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

interface CertFormState {
  employeeId: string
  certType: CertType
  certNo: string
  issuer: string
  validFrom: string
  validTo: string
  attachment: string
}

function formOf(cert?: CertificateVO): CertFormState {
  if (!cert) {
    return { employeeId: '', certType: 'HEALTH', certNo: '', issuer: '', validFrom: '', validTo: '', attachment: '' }
  }
  return {
    employeeId: cert.employeeId,
    certType: cert.certType,
    certNo: cert.certNo ?? '',
    issuer: cert.issuer ?? '',
    validFrom: cert.validFrom ?? '',
    validTo: cert.validTo ?? '',
    attachment: cert.attachment ?? '',
  }
}

function CertFormModal({
  employees,
  cert,
  onClose,
  onSaved,
}: {
  employees: { id: string; name: string }[]
  cert?: CertificateVO
  onClose: () => void
  onSaved: () => void
}) {
  const showToast = useAppStore((s) => s.showToast)
  const [form, setForm] = useState<CertFormState>(() => formOf(cert))
  const [err, setErr] = useState<Record<string, string>>({})
  const [saving, setSaving] = useState(false)

  const set = <K extends keyof CertFormState>(k: K, v: CertFormState[K]) => {
    setForm((f) => ({ ...f, [k]: v }) as CertFormState)
    setErr((e) => ({ ...e, [k]: '' }))
  }

  const submit = async () => {
    const next: Record<string, string> = {}
    if (!form.employeeId) next.employeeId = '请选择员工'
    if (!form.certNo.trim()) next.certNo = '请填写证照编号'
    if (form.validFrom && form.validTo && form.validFrom > form.validTo) next.validTo = '有效期结束不能早于开始'
    if (Object.keys(next).length) {
      setErr(next)
      return
    }
    setSaving(true)
    try {
      const cmd: CertificateSaveCmd = {
        employeeId: form.employeeId,
        certType: form.certType,
        certNo: form.certNo.trim(),
        issuer: form.issuer.trim() || undefined,
        validFrom: form.validFrom || undefined,
        validTo: form.validTo || undefined,
        attachment: form.attachment.trim() || undefined,
      }
      if (cert) await updateCertificate(cert.id, cmd)
      else await createCertificate(cmd)
      showToast(cert ? '已更新证照' : '已登记证照')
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
        kicker={cert ? 'CERTIFICATE · UPDATE' : 'CERTIFICATE · CREATE'}
        title={cert ? '编辑证照' : '登记证照'}
        sub="证照到期前 30 天进入预警；健康证过期会阻断上岗排班。"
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
                disabled={Boolean(cert)}
                onChange={(e) => set('employeeId', e.target.value)}
              >
                <option value="">请选择员工</option>
                {employees.map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.name}
                  </option>
                ))}
              </select>
              <span className="field-err">{err.employeeId}</span>
            </div>
            <div>
              <label className="field-label">证照类型</label>
              <select
                className="field"
                value={form.certType}
                onChange={(e) => set('certType', e.target.value as CertType)}
              >
                {(Object.keys(CERT_TYPE_LABEL) as CertType[]).map((k) => (
                  <option key={k} value={k}>
                    {CERT_TYPE_LABEL[k]}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="field-label">证照编号 *</label>
              <input
                className="field"
                value={form.certNo}
                onChange={(e) => set('certNo', e.target.value)}
                placeholder="如 HJ20261108001"
              />
              <span className="field-err">{err.certNo}</span>
            </div>
            <div>
              <label className="field-label">发证机构</label>
              <input
                className="field"
                value={form.issuer}
                onChange={(e) => set('issuer', e.target.value)}
                placeholder="如 市疾控中心"
              />
            </div>
            <div>
              <label className="field-label">有效期开始</label>
              <input
                className="field"
                type="date"
                value={form.validFrom}
                onChange={(e) => set('validFrom', e.target.value)}
              />
            </div>
            <div>
              <label className="field-label">有效期结束</label>
              <input
                className="field"
                type="date"
                value={form.validTo}
                onChange={(e) => set('validTo', e.target.value)}
              />
              <span className="field-err">{err.validTo}</span>
            </div>
          </div>
          <div>
            <label className="field-label">附件（扫描件 URL / 编号）</label>
            <input
              className="field"
              value={form.attachment}
              onChange={(e) => set('attachment', e.target.value)}
              placeholder="健康证正反面扫描件"
            />
          </div>
        </div>
      </div>
      <ModalFoot note="保存后按有效期自动计算剩余天数">
        <button className="btn btn-ghost" onClick={onClose} disabled={saving}>
          取消
        </button>
        <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
          {saving ? '保存中…' : '保存证照'}
        </button>
      </ModalFoot>
    </ModalShell>
  )
}

export default function CertificatesPage() {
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

  const [days, setDays] = useState(0)
  const [empFilter, setEmpFilter] = useState('')
  const [list, setList] = useState<CertificateVO[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [formOpen, setFormOpen] = useState<{ cert?: CertificateVO } | null>(null)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      let rows: CertificateVO[]
      if (empFilter) {
        rows = await listCertificates(empFilter)
        if (days > 0) rows = rows.filter((c) => c.remainingDays !== null && c.remainingDays <= days)
      } else if (days > 0) {
        rows = await expiringCertificates(days, storeId || undefined)
      } else {
        rows = await listCertificates()
      }
      setList(rows)
      setError('')
    } catch (e) {
      setError(errText(e))
    } finally {
      setLoading(false)
    }
  }, [empFilter, days, storeId])

  useEffect(() => {
    void load()
  }, [load])

  const soon30 = list.filter((c) => c.remainingDays !== null && c.remainingDays >= 0 && c.remainingDays <= 30).length
  const expired = list.filter((c) => c.remainingDays !== null && c.remainingDays < 0).length
  const noDeadline = list.filter((c) => c.remainingDays === null).length

  return (
    <section className="page active">
      <div className="page-head">
        <div>
          <p className="eyebrow">HR · CERTIFICATE</p>
          <h1 className="page-title">证照。</h1>
          <p className="page-desc">
            健康证、入职材料、培训证书统一台账。剩余天数为负数即已过期，过期健康证不得排班上岗。
          </p>
        </div>
        <div className="page-actions">
          <div className="page-date">
            台账 <b>{list.length}</b> 条 · 30 天内到期 {soon30}
          </div>
          {can('hr:cert') ? (
            <button className="btn btn-primary" onClick={() => setFormOpen({})}>
              <Icon name="i-plus" />
              登记证照
            </button>
          ) : null}
        </div>
      </div>

      <div className="member-stats">
        <div className="member-stat">
          <span>当前台账</span>
          <b>
            {list.length}
            <small>条</small>
          </b>
        </div>
        <div className="member-stat">
          <span>30 天内到期</span>
          <b>
            {soon30}
            <small>条</small>
          </b>
        </div>
        <div className="member-stat">
          <span>已过期</span>
          <b style={expired ? { color: 'var(--red)' } : undefined}>
            {expired}
            <small>条</small>
          </b>
        </div>
        <div className="member-stat">
          <span>无到期日</span>
          <b>
            {noDeadline}
            <small>条</small>
          </b>
        </div>
      </div>

      <div className="filter-row">
        <div className="filter-chips">
          {EXPIRY_FILTERS.map((f) => (
            <button
              key={f.days}
              className={`filter-chip ${days === f.days ? 'active' : ''}`}
              onClick={() => setDays(f.days)}
            >
              {f.label}
            </button>
          ))}
        </div>
        <div className="filter-tools">
          <select
            className="field"
            style={{ width: 150, height: 34 }}
            value={empFilter}
            onChange={(e) => setEmpFilter(e.target.value)}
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
        <table className="data-table dense" style={{ minWidth: 1020 }}>
          <thead>
            <tr>
              <th>员工</th>
              <th>类型</th>
              <th>证照编号</th>
              <th>发证机构</th>
              <th>有效期</th>
              <th>剩余天数</th>
              <th>附件</th>
              <th style={{ textAlign: 'right' }}>操作</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={8}>
                  <div className="table-empty">正在加载证照台账…</div>
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td colSpan={8}>
                  <div className="table-empty">{error}</div>
                </td>
              </tr>
            ) : list.length ? (
              list.map((c) => {
                const remaining = c.remainingDays
                return (
                  <tr key={c.id}>
                    <td>
                      <b>{empOptions.find((e) => e.id === c.employeeId)?.name ?? c.employeeId}</b>
                    </td>
                    <td>{CERT_TYPE_LABEL[c.certType]}</td>
                    <td>
                      <span className="num">{c.certNo ?? '—'}</span>
                    </td>
                    <td>{c.issuer ?? '—'}</td>
                    <td>
                      <span className="num">
                        {c.validFrom ?? '—'} ~ {c.validTo ?? '—'}
                      </span>
                    </td>
                    <td>
                      {remaining === null ? (
                        <span className="status-text muted">无到期日</span>
                      ) : (
                        <span
                          className="num"
                          style={remaining < 0 ? { color: 'var(--red)' } : remaining <= 30 ? { color: 'var(--amber)' } : undefined}
                        >
                          {remaining < 0 ? `已过期 ${Math.abs(remaining)} 天` : `${remaining} 天`}
                        </span>
                      )}
                    </td>
                    <td>
                      <span style={{ fontSize: 10, color: 'var(--muted)' }}>{c.attachment ?? '—'}</span>
                    </td>
                    <td>
                      <div className="row-actions">
                        {can('hr:cert') ? (
                          <button className="action-link" onClick={() => setFormOpen({ cert: c })}>
                            编辑
                          </button>
                        ) : null}
                      </div>
                    </td>
                  </tr>
                )
              })
            ) : (
              <tr>
                <td colSpan={8}>
                  <div className="table-empty">没有匹配的证照，换个筛选条件试试</div>
                </td>
              </tr>
            )}
          </tbody>
        </table>
        <div className="table-foot">
          <span>共 {list.length} 条 · 剩余天数由后端按有效期计算</span>
          <span>已过期证照在排班与考勤中阻断上岗</span>
        </div>
      </div>

      {formOpen ? (
        <CertFormModal
          employees={empOptions}
          cert={formOpen.cert}
          onClose={() => setFormOpen(null)}
          onSaved={() => {
            setFormOpen(null)
            void load()
          }}
        />
      ) : null}
    </section>
  )
}