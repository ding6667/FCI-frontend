import { useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { OpsPage } from '@/components/OpsPage'
import { LEVELS } from '@/lib/catalog'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'

const money = (value: number) => value.toFixed(2)

export default function AfterSalesPage() {
  const afterSales = useOperationsStore((s) => s.afterSales)
  const createAfterSale = useOperationsStore((s) => s.createAfterSale)
  const processAfterSale = useOperationsStore((s) => s.processAfterSale)
  const members = useAppStore((s) => s.members)
  const showToast = useAppStore((s) => s.showToast)

  const [open, setOpen] = useState(false)
  const [order, setOrder] = useState('')
  const [memberId, setMemberId] = useState(members[0]?.id ?? '')
  const [type, setType] = useState('坏果')
  const [hours, setHours] = useState(3)
  const [paid, setPaid] = useState(35.8)
  const [ratio, setRatio] = useState(30)
  const [restock, setRestock] = useState<'回库' | '报损'>('报损')
  const [proof, setProof] = useState(true)
  const [error, setError] = useState('')

  const amount = Math.round(paid * ratio / 100 * 100) / 100
  const counts = useMemo(() => ({
    pending: afterSales.filter((item) => item.status === '待复检').length,
    approval: afterSales.filter((item) => item.status === '待审批').length,
    refunded: afterSales.filter((item) => item.status === '已退款').length,
  }), [afterSales])

  const submit = async () => {
    const member = members.find((item) => item.id === memberId)
    if (!order.trim() || !member || !proof || hours < 0 || paid <= 0 || ratio <= 0 || ratio > 100) {
      setError('请完整填写原订单、会员、凭证、金额与占比')
      return
    }
    const created = await createAfterSale({
      order: order.trim(),
      member: member.name,
      level: member.level,
      type,
      paid,
      ratio: ratio / 100,
      hours,
      restock,
    })
    setOpen(false)
    setError('')
    if (created.status === '待复检') await processAfterSale(created.id)
    showToast(created.status === '已拒绝' ? '已超过签收后 24 小时，拒绝受理并记录' : '售后工单已受理')
  }

  return (
    <>
    <OpsPage
      eyebrow="AFTER SALES · 受理 / 复检 / 原路退款"
      title="售后退款。"
      description="核验订单凭证与售后时限；坏果、短重按可赔金额占比计算，退款必须原路返回并联动积分与券。"
      date={<><span>售后时限</span><b>签收后 24 小时</b></>}
      actions={<>
        <button className="btn btn-ghost" onClick={() => showToast('售后工单已刷新')}><Icon name="i-refresh" />刷新工单</button>
        <button className="btn btn-primary" onClick={() => setOpen(true)}><Icon name="i-plus" />受理售后</button>
      </>}
      stats={[
        { label: '待复检', value: counts.pending, unit: '单', tone: 'warn' },
        { label: '待审批', value: counts.approval, unit: '单', tone: 'warn' },
        { label: '今日已退款', value: counts.refunded, unit: '单', tone: 'green' },
        { label: '平均处理时长', value: 18, unit: '分钟' },
      ]}
      side={<>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>02</em>赔付计算</div></div></div>
          <div className="panel-body">
            <div className="money-summary">
              <div className="money-row"><span>可赔商品金额</span><b>¥35.80</b></div>
              <div className="money-row"><span>坏果占比</span><b>30%</b></div>
              <div className="money-row total"><span>应退金额</span><b>¥10.74</b></div>
            </div>
            <p className="page-desc">赔付金额 = 可赔商品实付 × 坏果占比，不超过该商品实付。</p>
          </div>
        </section>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>03</em>复检去向</div></div></div>
          <div className="panel-body">
            <div className="flow-steps"><span className="flow-step active">取件</span><span className="flow-arrow">→</span><span className="flow-step active">复检</span><span className="flow-arrow">→</span><span className="flow-step">原路退款</span><span className="flow-arrow">→</span><span className="flow-step">回库 / 报损</span></div>
            <div className="notice soft"><Icon name="i-info" /><span>可售商品复检后回原批次；不可售商品走报损审批，不直接恢复可售量。</span></div>
          </div>
        </section>
      </>}
    >
      <section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>01</em>售后工单</div><div className="panel-sub">按签收时间校验时限 · 高信用小额可走快赔</div></div></div>
        <div className="table-wrap">
          <table className="data-table compact-table">
            <thead><tr><th>工单 / 原订单</th><th>会员 / 渠道</th><th>类型</th><th>申请金额</th><th>状态</th><th style={{ textAlign: 'right' }}>操作</th></tr></thead>
            <tbody>{afterSales.map((item) => (
              <tr key={item.id}>
                <td><b>{item.no}</b><span className="sub">{item.order}</span></td>
                <td>{item.member}<span className="sub">{LEVELS[item.level].short} · {item.channel}</span></td>
                <td>{item.type}<span className="sub">签收 {item.hours} 小时</span></td>
                <td><span className="num">¥{money(item.amount)}</span><span className="sub">可赔 ¥{money(item.paid)} · {Math.round(item.ratio * 100)}%</span></td>
                <td><span className={`tag ${item.status === '已退款' ? 'tag-green' : item.status === '已拒绝' ? 'tag-red' : 'tag-amber'}`}>{item.status}</span></td>
                <td><div className="row-actions">{item.status === '待复检' ? <button className="action-link" onClick={async () => { const updated = await processAfterSale(item.id); showToast(updated?.status === '已退款' ? '高信用小额快赔完成，已原路退回' : '赔付已提交退款审批') }}>复检处理</button> : <button className="action-link" onClick={() => showToast(`${item.no} · ${item.status}`)}>详情</button>}</div></td>
              </tr>
            ))}</tbody>
          </table>
          <div className="table-foot"><span>拒绝受理与审批驳回均记录原因</span><span>退款后按规则回退积分、返还用券</span></div>
        </div>
      </section>
    </OpsPage>

    {open ? (
      <ModalShell onClose={() => setOpen(false)}>
        <ModalHead kicker="AFTER SALES INTAKE" title="受理店内售后" sub="核验原订单、签收时间与购买凭证，超时不可受理。" onClose={() => setOpen(false)} />
        <div className="modal-body">
          <div className="form-grid">
            <label className="full"><span className="field-label">原订单号</span><input className="field" value={order} onChange={(e) => setOrder(e.target.value)} placeholder="例如 O20261103-0162" /></label>
            <label><span className="field-label">会员</span><select className="field" value={memberId} onChange={(e) => setMemberId(e.target.value)}>{members.map((item) => <option key={item.id} value={item.id}>{item.name} · {LEVELS[item.level].short}</option>)}</select></label>
            <label><span className="field-label">售后类型</span><select className="field" value={type} onChange={(e) => setType(e.target.value)}><option>坏果</option><option>短重</option><option>退换货</option></select></label>
            <label><span className="field-label">签收至现在（小时）</span><input className="field" type="number" min={0} value={hours} onChange={(e) => setHours(Number(e.target.value))} /></label>
            <label><span className="field-label">可赔商品实付</span><input className="field" type="number" min={0} step="0.01" value={paid} onChange={(e) => setPaid(Number(e.target.value))} /></label>
            <label><span className="field-label">坏果 / 短重占比 %</span><input className="field" type="number" min={0} max={100} value={ratio} onChange={(e) => setRatio(Number(e.target.value))} /></label>
            <label><span className="field-label">应退金额</span><input className="field" readOnly value={`¥${money(amount)}`} /></label>
            <label><span className="field-label">复检去向</span><select className="field" value={restock} onChange={(e) => setRestock(e.target.value as '回库' | '报损')}><option>报损</option><option>回库</option></select></label>
            <label className="full"><span className="field-label">购买凭证</span><button type="button" className={`check-row ${proof ? 'on' : ''}`} style={{ width: '100%', textAlign: 'left' }} onClick={() => setProof((value) => !value)}><b>已核验小票 / 线上订单凭证</b><span className={`check-box ${proof ? 'on' : ''}`}><Icon name="i-check" /></span></button></label>
          </div>
          {error ? <span className="field-err">{error}</span> : null}
          <div className="notice soft"><Icon name="i-info" /><span>金卡及以上且金额不超过 ¥50 可小额快赔；其余退款进入审批，均原路退回。</span></div>
        </div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setOpen(false)}>取消</button><button className="btn btn-primary" onClick={submit}>提交售后</button></ModalFoot>
      </ModalShell>
    ) : null}
    </>
  )
}
