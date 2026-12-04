import { useMemo, useState, type ReactNode } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { OpsPage } from '@/components/OpsPage'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'
import type { License } from '@/types'

type LedgerTab = 'license' | 'purchase' | 'inspection' | 'loss' | 'cold'

const TAB_INFO: Record<LedgerTab, { title: string; sub: string }> = {
  license: { title: '门店证照', sub: '证照、人员健康与设备检定集中管理' },
  purchase: { title: '进货查验', sub: '供应商凭证、批次与验收结果绑定' },
  inspection: { title: '检查记录', sub: '卫生、消毒、设备与人员检查留痕' },
  loss: { title: '损耗台账', sub: '临期、报损与售后损耗统一归集' },
  cold: { title: '冷链温控', sub: '温度自动采集，异常记录可追溯' },
}

const money = (value: number) => value.toFixed(2)

export default function LedgerPage() {
  const licenses = useOperationsStore((s) => s.licenses)
  const receiving = useOperationsStore((s) => s.receiving)
  const inspections = useOperationsStore((s) => s.inspections)
  const lossLedger = useOperationsStore((s) => s.lossLedger)
  const coldRecords = useOperationsStore((s) => s.coldRecords)
  const addInspection = useOperationsStore((s) => s.addInspection)
  const renewLicense = useOperationsStore((s) => s.renewLicense)
  const employee = useAppStore((s) => s.employee)
  const showToast = useAppStore((s) => s.showToast)

  const [tab, setTab] = useState<LedgerTab>('license')
  const [inspectionOpen, setInspectionOpen] = useState(false)
  const [inspectionType, setInspectionType] = useState('晨间卫生')
  const [inspectionResult, setInspectionResult] = useState<'合格' | '异常'>('合格')
  const [area, setArea] = useState('收银台 / 果切柜')
  const [note, setNote] = useState('')
  const [license, setLicense] = useState<License | null>(null)
  const [expiry, setExpiry] = useState('2027-11-30')
  const [licenseNo, setLicenseNo] = useState('')
  const [error, setError] = useState('')

  const stats = useMemo(() => ({
    valid: licenses.filter((item) => item.status === '有效').length,
    expiring: licenses.filter((item) => item.days <= 30 || item.status === '临期').length,
    alerts: coldRecords.filter((item) => item.result === '异常').length,
    loss: lossLedger.reduce((sum, item) => sum + item.amount, 0),
  }), [licenses, coldRecords, lossLedger])

  const count = tab === 'license' ? licenses.length : tab === 'purchase' ? receiving.length : tab === 'inspection' ? inspections.length : tab === 'loss' ? lossLedger.length : coldRecords.length

  const head: ReactNode = tab === 'license' ? <><th>名称 / 编号</th><th>持有人 / 设备</th><th>有效期</th><th>状态</th><th style={{ textAlign: 'right' }}>操作</th></>
    : tab === 'purchase' ? <><th>验收单 / 商品</th><th>供应商</th><th>索证</th><th>实收</th><th>状态</th></>
      : tab === 'inspection' ? <><th>时间</th><th>检查类型</th><th>区域</th><th>结果</th><th>检查人 / 备注</th></>
        : tab === 'loss' ? <><th>时间 / 商品</th><th>批次</th><th>数量</th><th>损耗金额</th><th>原因 / 审批</th></>
          : <><th>采集时间</th><th>设备</th><th>温度</th><th>标准</th><th>结果 / 来源</th></>

  const rows: ReactNode = tab === 'license' ? licenses.map((item) => <tr key={item.id}><td><b>{item.name}</b><span className="sub">{item.no}</span></td><td>{item.holder}</td><td><span className="num">{item.expiry}</span><span className="sub">剩余 {item.days} 天</span></td><td><span className={`tag ${item.status === '有效' ? 'tag-green' : 'tag-amber'}`}>{item.status}</span></td><td><button className="action-link" onClick={() => { setLicense(item); setExpiry(item.expiry); setLicenseNo(`${item.no}-R`); setError('') }}>{item.status === '有效' ? '查看 / 更新' : '续期'}</button></td></tr>)
    : tab === 'purchase' ? receiving.map((item) => <tr key={item.id}><td><b>{item.name}</b><span className="sub">{item.no}</span></td><td>{item.supplier}</td><td><span className={`doc-chip ${item.cert ? 'ok' : 'bad'}`}>{item.cert ? '齐全' : '缺失'}</span></td><td>{item.actual ?? '—'} {item.unit}</td><td><span className={`tag ${item.status === '已入库' ? 'tag-green' : 'tag-amber'}`}>{item.status}</span></td></tr>)
      : tab === 'inspection' ? inspections.map((item) => <tr key={item.id}><td className="num">{item.time}</td><td>{item.type}</td><td>{item.area}</td><td><span className={`tag ${item.result === '合格' ? 'tag-green' : 'tag-red'}`}>{item.result}</span></td><td>{item.by}<span className="sub">{item.note}</span></td></tr>)
        : tab === 'loss' ? lossLedger.map((item) => <tr key={item.id}><td><b>{item.name}</b><span className="sub">{item.time}</span></td><td>{item.batch}</td><td>{item.qty} {item.unit}</td><td className="num">¥{money(item.amount)}</td><td>{item.reason}<span className="sub">{item.approval}</span></td></tr>)
          : coldRecords.map((item) => <tr key={item.id}><td className="num">{item.time}</td><td>{item.device}</td><td><span className={`temp-reading ${item.result === '异常' ? 'bad' : ''}`}>{item.temp}℃</span></td><td>{item.limit}</td><td><span className={`tag ${item.result === '正常' ? 'tag-green' : 'tag-red'}`}>{item.result}</span><span className="sub">{item.by}</span></td></tr>)

  const submitInspection = async () => {
    if (!area.trim() || !note.trim()) {
      setError('请填写检查区域与检查记录')
      return
    }
    await addInspection({ type: inspectionType, area: area.trim(), result: inspectionResult, by: employee.name || '当前员工', note: note.trim() })
    setTab('inspection')
    setInspectionOpen(false)
    setError('')
    showToast('检查记录已写入食安台账')
  }

  const submitRenew = async () => {
    if (!license || !expiry || !licenseNo.trim()) {
      setError('请填写有效期与证书编号')
      return
    }
    await renewLicense(license.id, expiry, licenseNo.trim())
    setLicense(null)
    setError('')
    showToast('证照续期已保存，原记录已保留')
  }

  return (
    <>
    <OpsPage
      eyebrow="STORE COMPLIANCE · 证照 / 进货 / 检查 / 损耗 / 冷链"
      title="门店证照与台账。"
      description="集中查看证照有效期、进货查验、卫生检查、损耗与冷链记录；临期证照与温度异常自动预警。"
      date={<><span>检查周期</span><b>每日 / 每批次</b></>}
      actions={<>
        <button className="btn btn-ghost" onClick={() => showToast('当前台账已导出为 CSV')}><Icon name="i-receipt" />导出台账</button>
        <button className="btn btn-primary" onClick={() => setInspectionOpen(true)}><Icon name="i-plus" />新增检查</button>
      </>}
      stats={[
        { label: '有效证照', value: stats.valid, unit: '张', tone: 'green' },
        { label: '30 天内到期', value: stats.expiring, unit: '张', tone: 'warn' },
        { label: '温度异常', value: stats.alerts, unit: '次', tone: 'red' },
        { label: '今日损耗', value: `¥${money(stats.loss)}` },
      ]}
      side={<>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>02</em>证照预警</div></div></div>
          <div className="panel-body">{licenses.filter((item) => item.days <= 30).map((item) => <div className="license-card" key={item.id}><div className="license-head"><h4>{item.name}</h4><span className="tag tag-amber">{item.days} 天后到期</span></div><div className="license-meta"><span>持有人<b>{item.holder}</b></span><span>到期日<b>{item.expiry}</b></span></div><button className="btn btn-ghost btn-sm" style={{ marginTop: 10 }} onClick={() => { setLicense(item); setExpiry(item.expiry); setLicenseNo(`${item.no}-R`) }}>发起续期</button></div>) || <div className="notice green"><Icon name="i-check" /><span>暂无 30 天内到期证照</span></div>}</div>
        </section>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>03</em>今日食安检查</div></div></div>
          <div className="panel-body"><div className="metric-list">
            <div className="metric-row"><span>晨间消毒</span><b style={{ color: 'var(--green)' }}>已完成</b></div>
            <div className="metric-row"><span>员工健康晨检</span><b style={{ color: 'var(--green)' }}>6 / 6</b></div>
            <div className="metric-row"><span>冷柜温度</span><b className="temp-reading">2.8℃ / 4.1℃</b></div>
            <div className="metric-row"><span>电子秤检定</span><b style={{ color: 'var(--green)' }}>有效</b></div>
          </div></div>
        </section>
      </>}
    >
      <section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>01</em>{TAB_INFO[tab].title}</div><div className="panel-sub">{TAB_INFO[tab].sub}</div></div></div>
        <div className="panel-body" style={{ paddingBottom: 8 }}><div className="filter-chips">{(Object.keys(TAB_INFO) as LedgerTab[]).map((key) => <button key={key} className={`filter-chip ${tab === key ? 'active' : ''}`} onClick={() => setTab(key)}>{TAB_INFO[key].title}</button>)}</div></div>
        <div className="table-wrap"><table className="data-table compact-table"><thead><tr>{head}</tr></thead><tbody>{rows}</tbody></table><div className="table-foot"><span>共 {count} 条记录</span><span>电子台账只追加不覆盖原始记录</span></div></div>
      </section>
    </OpsPage>

    {inspectionOpen ? (
      <ModalShell onClose={() => setInspectionOpen(false)}>
        <ModalHead kicker="FOOD SAFETY CHECK" title="新增门店检查" sub="检查结果写入食安台账，异常项需登记整改。" onClose={() => setInspectionOpen(false)} />
        <div className="modal-body"><div className="form-grid">
          <label><span className="field-label">检查类型</span><select className="field" value={inspectionType} onChange={(e) => setInspectionType(e.target.value)}><option>晨间卫生</option><option>冷柜温控</option><option>设备清洁</option><option>人员健康</option></select></label>
          <label><span className="field-label">检查结果</span><select className="field" value={inspectionResult} onChange={(e) => setInspectionResult(e.target.value as '合格' | '异常')}><option>合格</option><option>异常</option></select></label>
          <label className="full"><span className="field-label">检查区域</span><input className="field" value={area} onChange={(e) => setArea(e.target.value)} /></label>
          <label className="full"><span className="field-label">检查记录</span><textarea className="field" value={note} onChange={(e) => setNote(e.target.value)} placeholder="填写检查情况与整改要求" /></label>
        </div>{error ? <span className="field-err">{error}</span> : null}</div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setInspectionOpen(false)}>取消</button><button className="btn btn-primary" onClick={submitInspection}>保存检查</button></ModalFoot>
      </ModalShell>
    ) : null}

    {license ? (
      <ModalShell onClose={() => setLicense(null)}>
        <ModalHead kicker={`LICENSE · ${license.no}`} title={license.name} sub={`${license.holder} · 当前有效期至 ${license.expiry}`} onClose={() => setLicense(null)} />
        <div className="modal-body">
          <label className="field-label">更新有效期至</label><input className="field" type="date" value={expiry} onChange={(e) => setExpiry(e.target.value)} />
          <label className="field-label" style={{ marginTop: 10 }}>新证书编号</label><input className="field" value={licenseNo} onChange={(e) => setLicenseNo(e.target.value)} />
          {error ? <span className="field-err">{error}</span> : null}
          <div className="notice soft"><Icon name="i-info" /><span>更新后保留原证照记录，新记录追加至电子台账。</span></div>
        </div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setLicense(null)}>取消</button><button className="btn btn-primary" onClick={submitRenew}>保存续期</button></ModalFoot>
      </ModalShell>
    ) : null}
    </>
  )
}
