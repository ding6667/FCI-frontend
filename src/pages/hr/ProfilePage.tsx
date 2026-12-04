import { useCallback, useEffect, useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { getEmployeeProfile, updateEmployeeProfile } from '@/api/hr'
import type { CertType, EmployeeProfileVO, EmployeeProfileSaveCmd } from '@/api/types'
import { STATUS_LABEL } from '@/data/adminMock'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const CERT_TYPE_LABEL: Record<CertType, string> = {
  HEALTH: '健康证',
  ONBOARD: '入职材料',
  TRAINING: '培训证书',
  OTHER: '其他',
}

const GENDER_LABEL: Record<number, string> = { 1: '男', 2: '女' }
const EMPLOYMENT_LABEL: Record<number, string> = { 1: '全职', 2: '兼职', 3: '小时工' }

function errText(e: unknown): string {
  const err = e as { code?: string; message?: string }
  if (err && typeof err.code === 'string' && err.code) return `${err.code} · ${err.message ?? '请求失败'}`
  return e instanceof Error ? e.message : '请求失败'
}

interface ProfileFormState {
  birthDate: string
  gender: string
  emergencyContact: string
  emergencyPhone: string
  address: string
  employmentType: string
  probationEnd: string
  contractStart: string
  contractEnd: string
  leaveDate: string
}

function formOf(p: EmployeeProfileVO): ProfileFormState {
  return {
    birthDate: p.birthDate ?? '',
    gender: p.gender == null ? '' : String(p.gender),
    emergencyContact: p.emergencyContact ?? '',
    emergencyPhone: p.emergencyPhone ?? '',
    address: p.address ?? '',
    employmentType: p.employmentType == null ? '' : String(p.employmentType),
    probationEnd: p.probationEnd ?? '',
    contractStart: p.contractStart ?? '',
    contractEnd: p.contractEnd ?? '',
    leaveDate: p.leaveDate ?? '',
  }
}

export default function ProfilePage() {
  const can = useAppStore((s) => s.can)
  const showToast = useAppStore((s) => s.showToast)
  const myEmpId = useAppStore((s) => s.employee.id)
  const employees = useAdminStore((s) => s.employees)
  const refreshAdmin = useAdminStore((s) => s.refresh)

  useEffect(() => {
    void refreshAdmin()
  }, [refreshAdmin])

  const empOptions = useMemo(() => employees.map((e) => ({ id: e.id, name: `${e.empName}（${e.empNo}）` })), [employees])

  const [empId, setEmpId] = useState('')
  const [profile, setProfile] = useState<EmployeeProfileVO | null>(null)
  const [form, setForm] = useState<ProfileFormState | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  // 首屏默认打开当前登录员工的档案
  useEffect(() => {
    if (empId) return
    if (myEmpId && employees.some((e) => e.id === myEmpId)) setEmpId(myEmpId)
    else if (employees.length) setEmpId(employees[0].id)
  }, [empId, myEmpId, employees])

  const load = useCallback(async () => {
    if (!empId) return
    setLoading(true)
    try {
      const vo = await getEmployeeProfile(empId)
      setProfile(vo)
      setForm(formOf(vo))
      setError('')
    } catch (e) {
      setProfile(null)
      setForm(null)
      setError(errText(e))
    } finally {
      setLoading(false)
    }
  }, [empId])

  useEffect(() => {
    void load()
  }, [load])

  const set = <K extends keyof ProfileFormState>(k: K, v: ProfileFormState[K]) => {
    setForm((f) => (f ? ({ ...f, [k]: v } as ProfileFormState) : f))
  }

  const submit = async () => {
    if (!profile || !form) return
    const cmd: EmployeeProfileSaveCmd = {
      birthDate: form.birthDate || undefined,
      gender: form.gender ? Number(form.gender) : undefined,
      emergencyContact: form.emergencyContact.trim() || undefined,
      emergencyPhone: form.emergencyPhone.trim() || undefined,
      address: form.address.trim() || undefined,
      employmentType: form.employmentType ? Number(form.employmentType) : undefined,
      probationEnd: form.probationEnd || undefined,
      contractStart: form.contractStart || undefined,
      contractEnd: form.contractEnd || undefined,
      leaveDate: form.leaveDate || undefined,
    }
    setSaving(true)
    try {
      await updateEmployeeProfile(profile.id, cmd)
      showToast(`已更新 ${profile.empName} 的档案扩展信息`)
      await load()
    } catch (e) {
      showToast(errText(e), true)
    } finally {
      setSaving(false)
    }
  }

  const editable = can('employee:edit')

  return (
    <section className="page active">
      <div className="page-head">
        <div>
          <p className="eyebrow">HR · PROFILE</p>
          <h1 className="page-title">人事档案。</h1>
          <p className="page-desc">
            在基础员工档案之上补充合同、紧急联系人与证照信息。身份证号脱敏只读，不可在此修改。
          </p>
        </div>
        <div className="page-actions">
          <div className="page-date">
            当前员工 <b>{profile?.empName ?? '未选择'}</b>
          </div>
          <select
            className="field"
            style={{ width: 220, height: 34 }}
            value={empId}
            onChange={(e) => setEmpId(e.target.value)}
          >
            <option value="">选择员工</option>
            {empOptions.map((e) => (
              <option key={e.id} value={e.id}>
                {e.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      {loading ? (
        <div className="table-wrap">
          <div className="table-empty">正在加载人事档案…</div>
        </div>
      ) : error ? (
        <div className="table-wrap">
          <div className="table-empty">{error}</div>
        </div>
      ) : !profile || !form ? (
        <div className="table-wrap">
          <div className="table-empty">请选择一名员工查看档案</div>
        </div>
      ) : (
        <>
          <div className="member-stats">
            <div className="member-stat">
              <span>工号</span>
              <b>{profile.empNo}</b>
            </div>
            <div className="member-stat">
              <span>岗位</span>
              <b style={{ fontSize: 15 }}>{profile.jobTitle ?? '—'}</b>
            </div>
            <div className="member-stat">
              <span>在职状态</span>
              <b style={{ fontSize: 15 }}>{STATUS_LABEL[profile.status] ?? profile.status}</b>
            </div>
            <div className="member-stat">
              <span>证照</span>
              <b>
                {profile.certificates.length}
                <small>条</small>
              </b>
            </div>
          </div>

          <div className="table-wrap">
            <div className="table-foot" style={{ borderTop: 0 }}>
              <span>基本信息（只读）</span>
              <span>身份证号已脱敏</span>
            </div>
            <div className="modal-body" style={{ padding: '4px 13px 12px' }}>
              <div className="kv-grid">
                <div className="kv">
                  <span>姓名</span>
                  <b>{profile.empName}</b>
                </div>
                <div className="kv">
                  <span>门店</span>
                  <b>{profile.storeName ?? '区域'}</b>
                </div>
                <div className="kv">
                  <span>入职日期</span>
                  <b className="mono">{profile.entryDate ?? '—'}</b>
                </div>
                <div className="kv">
                  <span>身份证号（脱敏）</span>
                  <b className="mono">{profile.idCard ?? '未登记'}</b>
                </div>
                <div className="kv">
                  <span>直属上级</span>
                  <b>{profile.supervisorName ?? '—'}</b>
                </div>
                <div className="kv">
                  <span>离职日期</span>
                  <b className="mono">{profile.leaveDate ?? '—'}</b>
                </div>
              </div>
            </div>
          </div>

          <div className="table-wrap" style={{ marginTop: 12 }}>
            <div className="table-foot" style={{ borderTop: 0 }}>
              <span>扩展信息</span>
              <span>{editable ? '修改后写入审计日志' : '无编辑权限，只读展示'}</span>
            </div>
            <div className="modal-body" style={{ padding: '4px 13px 12px' }}>
              <div className="form-block">
                <div className="form-cols">
                  <div>
                    <label className="field-label">出生日期</label>
                    <input
                      className="field"
                      type="date"
                      value={form.birthDate}
                      disabled={!editable}
                      onChange={(e) => set('birthDate', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="field-label">性别</label>
                    <select
                      className="field"
                      value={form.gender}
                      disabled={!editable}
                      onChange={(e) => set('gender', e.target.value)}
                    >
                      <option value="">未填</option>
                      <option value="1">{GENDER_LABEL[1]}</option>
                      <option value="2">{GENDER_LABEL[2]}</option>
                    </select>
                  </div>
                  <div>
                    <label className="field-label">用工类型</label>
                    <select
                      className="field"
                      value={form.employmentType}
                      disabled={!editable}
                      onChange={(e) => set('employmentType', e.target.value)}
                    >
                      <option value="">未填</option>
                      <option value="1">{EMPLOYMENT_LABEL[1]}</option>
                      <option value="2">{EMPLOYMENT_LABEL[2]}</option>
                      <option value="3">{EMPLOYMENT_LABEL[3]}</option>
                    </select>
                  </div>
                  <div>
                    <label className="field-label">紧急联系人</label>
                    <input
                      className="field"
                      value={form.emergencyContact}
                      disabled={!editable}
                      onChange={(e) => set('emergencyContact', e.target.value)}
                      placeholder="姓名 / 关系"
                    />
                  </div>
                  <div>
                    <label className="field-label">紧急联系电话</label>
                    <input
                      className="field"
                      value={form.emergencyPhone}
                      disabled={!editable}
                      onChange={(e) => set('emergencyPhone', e.target.value)}
                      placeholder="13800000000"
                    />
                  </div>
                  <div>
                    <label className="field-label">试用期结束</label>
                    <input
                      className="field"
                      type="date"
                      value={form.probationEnd}
                      disabled={!editable}
                      onChange={(e) => set('probationEnd', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="field-label">合同开始</label>
                    <input
                      className="field"
                      type="date"
                      value={form.contractStart}
                      disabled={!editable}
                      onChange={(e) => set('contractStart', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="field-label">合同结束</label>
                    <input
                      className="field"
                      type="date"
                      value={form.contractEnd}
                      disabled={!editable}
                      onChange={(e) => set('contractEnd', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="field-label">离职日期</label>
                    <input
                      className="field"
                      type="date"
                      value={form.leaveDate}
                      disabled={!editable}
                      onChange={(e) => set('leaveDate', e.target.value)}
                    />
                  </div>
                </div>
                <div>
                  <label className="field-label">住址</label>
                  <input
                    className="field"
                    value={form.address}
                    disabled={!editable}
                    onChange={(e) => set('address', e.target.value)}
                    placeholder="门店所在城市 · 详细地址"
                  />
                </div>
              </div>
              {editable ? (
                <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 10 }}>
                  <button className="btn btn-ghost" onClick={() => setForm(formOf(profile))} disabled={saving}>
                    <Icon name="i-refresh" />
                    重置
                  </button>
                  <button className="btn btn-primary" onClick={() => void submit()} disabled={saving}>
                    {saving ? '保存中…' : '保存扩展信息'}
                  </button>
                </div>
              ) : null}
            </div>
          </div>

          <div className="table-wrap" style={{ marginTop: 12 }}>
            <div className="table-foot" style={{ borderTop: 0 }}>
              <span>证照记录</span>
              <span>共 {profile.certificates.length} 条 · 证照维护见「人事管理 / 证照管理」</span>
            </div>
            <table className="data-table dense">
              <thead>
                <tr>
                  <th>类型</th>
                  <th>证照编号</th>
                  <th>发证机构</th>
                  <th>有效期</th>
                  <th>剩余天数</th>
                </tr>
              </thead>
              <tbody>
                {profile.certificates.length ? (
                  profile.certificates.map((c) => (
                    <tr key={c.id}>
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
                        {c.remainingDays === null ? (
                          <span className="status-text muted">无到期日</span>
                        ) : (
                          <span className="num" style={c.remainingDays < 0 ? { color: 'var(--red)' } : undefined}>
                            {c.remainingDays < 0 ? `已过期 ${Math.abs(c.remainingDays)} 天` : `${c.remainingDays} 天`}
                          </span>
                        )}
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan={5}>
                      <div className="table-empty">该员工还没有登记证照</div>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  )
}