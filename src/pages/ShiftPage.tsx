import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { OpsPage } from '@/components/OpsPage'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'

const money = (value: number) => value.toFixed(2)

export default function ShiftPage() {
  const navigate = useNavigate()
  const queued = useAppStore((s) => s.queued)
  const held = useAppStore((s) => s.held)
  const employee = useAppStore((s) => s.employee)
  const showToast = useAppStore((s) => s.showToast)
  const shiftClosed = useOperationsStore((s) => s.shiftClosed)
  const shiftReceiver = useOperationsStore((s) => s.shiftReceiver)
  const closeShift = useOperationsStore((s) => s.closeShift)

  const [cashCount, setCashCount] = useState(9140)
  const [receiver, setReceiver] = useState('')
  const [heldChoice, setHeldChoice] = useState<'继续挂单' | '作废'>('继续挂单')
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [error, setError] = useState('')

  const cash = 8640
  const scan = 3846.5
  const total = cash + scan
  const expected = cash + 500
  const rawDiff = Math.round((cashCount - expected) * 100) / 100
  const absDiff = Math.abs(rawDiff)
  const tier = absDiff <= 1 ? '正常' : absDiff <= 10 ? '需说明' : '锁定追责'
  const diffColor = absDiff <= 1 ? 'var(--green)' : absDiff <= 10 ? 'var(--orange)' : 'var(--red)'

  const requestClose = () => {
    if (!receiver.trim()) {
      setError('请填写接班人姓名后再交班')
      return
    }
    setError('')
    if (absDiff > 10) {
      showToast('现金差异超过 ¥10，日结已锁定并提交追责审批', true)
      navigate('/app/admin/approvals')
      return
    }
    setConfirmOpen(true)
  }

  const finalize = async () => {
    await closeShift(receiver.trim())
    setConfirmOpen(false)
    showToast(`交班完成：日结单已生成，${receiver.trim()} 已接班`)
  }

  return (
    <>
    <OpsPage
      equal
      eyebrow="SHIFT CLOSE · A 班 / A01"
      title="交班日结。"
      description="按支付方式汇总应收，核对现金实点、离线补传、设备状态与未取挂单；双方确认后才完成交班。"
      date={<><span>班次</span><b>07:00 — 15:00</b></>}
      actions={<>
        <button className="btn btn-ghost" onClick={() => showToast('班次汇总已重新计算')}><Icon name="i-refresh" />重新汇总</button>
        <button className="btn btn-primary" disabled={shiftClosed} onClick={requestClose}><Icon name="i-shift" />{shiftClosed ? '已完成交班' : '确认交班'}</button>
      </>}
      stats={[
        { label: '销售应收合计', value: `¥${total.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`, tone: 'green' },
        { label: '现金应收', value: `¥${money(cash)}` },
        { label: '扫码应收', value: `¥${money(scan)}`, tone: 'warn' },
        { label: '现金长短款', value: `${rawDiff > 0 ? '+' : rawDiff < 0 ? '-' : ''}¥${money(absDiff)}`, tone: absDiff <= 1 ? 'green' : absDiff <= 10 ? 'warn' : 'red' },
      ]}
      side={<section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>02</em>班次交接清单</div><div className="panel-sub">未完成事项必须逐项明确处理</div></div></div>
        <div className="panel-body">
          <div className="flow-steps"><span className="flow-step active">销售汇总</span><span className="flow-arrow">→</span><span className="flow-step active">现金核对</span><span className="flow-arrow">→</span><span className="flow-step active">异常交接</span><span className="flow-arrow">→</span><span className={`flow-step ${shiftClosed ? 'active' : ''}`}>双方确认</span></div>
          <div className="check-list">
            <div className="check-row"><b>未取挂单</b><span className={`doc-chip ${held ? 'bad' : 'ok'}`}>{held ? '1 笔 · 需显式交接' : '无'}</span></div>
            <div className="check-row"><b>离线待补传</b><span className={`doc-chip ${queued ? 'bad' : 'ok'}`}>{queued} 笔</span></div>
            <div className="check-row"><b>电子秤 / 小票机</b><span className="doc-chip ok">正常</span></div>
            <div className="check-row"><b>手工改重记录</b><span>0 条</span></div>
          </div>
          <div style={{ marginTop: 13 }}><span className="field-label">未取挂单处理</span><div className="radio-cards" style={{ gridTemplateColumns: '1fr 1fr' }}><button className={`radio-card ${heldChoice === '继续挂单' ? 'active' : ''}`} onClick={() => setHeldChoice('继续挂单')}><b>显式交接</b><span>保留挂单，交由下一班继续</span></button><button className={`radio-card ${heldChoice === '作废' ? 'active' : ''}`} onClick={() => setHeldChoice('作废')}><b>作废挂单</b><span>顾客已取消，记录原因后作废</span></button></div></div>
          <div className="signature-grid"><div className="signature-box"><span>交出人</span><b>{employee.name || '当前员工'} · {employee.role || '值班店长'}</b></div><div className="signature-box"><span>接班人</span><input className="field" value={receiver} onChange={(e) => setReceiver(e.target.value)} placeholder={shiftReceiver || '输入接班人姓名'} disabled={shiftClosed} /></div></div>
          {error ? <span className="field-err">{error}</span> : null}
          {shiftClosed ? <div className="notice green"><Icon name="i-check" /><span>交班已完成，接班人：{shiftReceiver}。</span></div> : null}
        </div>
      </section>}
    >
      <section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>01</em>支付方式汇总</div><div className="panel-sub">按实收渠道归集 · 不包含撤销单</div></div></div>
        <div className="panel-body">
          <div className="metric-list">
            <div className="metric-row"><span><Icon name="i-cash" style={{ width: 14, height: 14, verticalAlign: -3, marginRight: 7 }} />现金</span><b>¥{money(cash)}</b></div>
            <div className="metric-row"><span><Icon name="i-wechat" style={{ width: 14, height: 14, verticalAlign: -3, marginRight: 7 }} />微信支付</span><b>¥2,280.50</b></div>
            <div className="metric-row"><span><Icon name="i-alipay" style={{ width: 14, height: 14, verticalAlign: -3, marginRight: 7 }} />支付宝</span><b>¥1,566.00</b></div>
            <div className="metric-row"><span><Icon name="i-wallet" style={{ width: 14, height: 14, verticalAlign: -3, marginRight: 7 }} />会员余额</span><b>¥0.00</b></div>
            <div className="metric-row total"><span>应收合计</span><b>¥{money(total)}</b></div>
          </div>
          <div className="cash-count-box"><label><span>现金实点（含备用金）</span><input className="field" type="number" step="0.01" value={cashCount} onChange={(e) => setCashCount(Number(e.target.value))} /></label><div className="metric-row" style={{ marginTop: 10 }}><span>现金应收 + 开班备用金</span><b>¥{money(expected)}</b></div><div className="metric-row total"><span>差异 <small style={{ fontFamily: 'var(--sans)', fontSize: 9 }}>· {tier}</small></span><b style={{ color: diffColor }}>{rawDiff > 0 ? '+' : rawDiff < 0 ? '-' : ''}¥{money(absDiff)}</b></div></div>
          <div className="notice soft"><Icon name="i-info" /><span>差异 ≤ ¥1 为正常，¥1–¥10 需说明，超过 ¥10 锁定日结并提交追责审批。</span></div>
        </div>
      </section>
      <section className="panel ops-panel" style={{ marginTop: 14 }}>
        <div className="panel-head"><div><div className="panel-title"><em>03</em>异常与离线补传</div><div className="panel-sub">单边差异、离线队列、手工改重分别列示</div></div></div>
        <div className="table-wrap"><table className="data-table compact-table"><thead><tr><th>异常类型</th><th>笔数</th><th>金额 / 数量</th><th>处理口径</th><th>状态</th></tr></thead><tbody>
          <tr><td>未取挂单</td><td className="num">{held ? 1 : 0}</td><td>笔</td><td>{held ? '显式交接或作废，不静默结转' : '无未取挂单'}</td><td><span className={`tag ${held ? 'tag-amber' : 'tag-green'}`}>{held ? '待确认' : '已完成'}</span></td></tr>
          <tr><td>离线交易补传</td><td className="num">{queued}</td><td>笔</td><td>联网后自动补传，按幂等键去重</td><td><span className={`tag ${queued ? 'tag-amber' : 'tag-green'}`}>{queued ? '待补传' : '已完成'}</span></td></tr>
          <tr><td>手工改重</td><td className="num">0</td><td>条</td><td>保留原称重，追加改重记录</td><td><span className="tag tag-green">已留痕</span></td></tr>
          <tr><td>单边差异</td><td className="num">1</td><td>笔</td><td>不重复计入现金长短款</td><td><span className="tag tag-green">已单列</span></td></tr>
        </tbody></table></div>
      </section>
    </OpsPage>

    {confirmOpen ? (
      <ModalShell onClose={() => setConfirmOpen(false)} width="min(480px,100%)">
        <ModalHead kicker="SHIFT CONFIRM · A01" title="确认交班" sub={`A 班 07:00–15:00 · 交出人 ${employee.name || '当前员工'} · 接班人 ${receiver.trim()}`} onClose={() => setConfirmOpen(false)} />
        <div className="modal-body"><div className="metric-list"><div className="metric-row"><span>销售应收</span><b>¥{money(total)}</b></div><div className="metric-row"><span>现金差异</span><b>¥{money(rawDiff)}</b></div><div className="metric-row"><span>未取挂单</span><b>{held ? heldChoice : '无'}</b></div><div className="metric-row"><span>离线待补传</span><b>{queued} 笔</b></div></div><div className="notice green"><Icon name="i-check" /><span>双方确认后生成日结单并推送财务对账；交接记录与异常清单一并保存。</span></div></div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setConfirmOpen(false)}>再核对</button><button className="btn btn-primary" onClick={finalize}>确认交班并打印</button></ModalFoot>
      </ModalShell>
    ) : null}
    </>
  )
}
