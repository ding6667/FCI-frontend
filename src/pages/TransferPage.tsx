import { useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { OpsPage, Timeline } from '@/components/OpsPage'
import { PRODUCTS } from '@/data/mock'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'

export default function TransferPage() {
  const transfers = useOperationsStore((s) => s.transfers)
  const requestTransfer = useOperationsStore((s) => s.requestTransfer)
  const advanceTransfer = useOperationsStore((s) => s.advanceTransfer)
  const inventory = useAppStore((s) => s.inventory)
  const employee = useAppStore((s) => s.employee)
  const showToast = useAppStore((s) => s.showToast)

  const availableItems = inventory.filter((item) => item.onHand - item.locked > 0)
  const [open, setOpen] = useState(false)
  const [inventoryId, setInventoryId] = useState(availableItems[0]?.id ?? '')
  const [to, setTo] = useState('玉林路店')
  const [qty, setQty] = useState(5)
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')

  const selected = inventory.find((item) => item.id === inventoryId) ?? availableItems[0]
  const product = PRODUCTS.find((item) => item.name === selected?.name)
  const available = selected ? Math.round((selected.onHand - selected.locked) * 100) / 100 : 0
  const counts = useMemo(() => ({
    pending: transfers.filter((item) => item.status === '待审批').length,
    ready: transfers.filter((item) => item.status === '待出库').length,
    transit: transfers.filter((item) => item.status === '在途').length,
    done: transfers.filter((item) => item.status === '已完成').length,
  }), [transfers])

  const submit = async () => {
    if (!selected || qty <= 0) {
      setError('请选择批次并填写大于 0 的调拨数量')
      return
    }
    if (qty > available) {
      setError('调拨数量超过当前可用量')
      return
    }
    if ((product?.remain ?? 7) < 3) {
      setError(`该批次剩余效期 ${product?.remain ?? 0} 天，少于鲜果调拨标准 3 天`)
      return
    }
    await requestTransfer({
      name: selected.name,
      batch: selected.batch,
      qty,
      unit: selected.unit,
      to,
      remain: product?.remain ?? 7,
      applicant: employee.name || '当前员工',
    })
    setOpen(false)
    setError('')
    showToast(`调拨申请已提交${reason.trim() ? `：${reason.trim()}` : '，审批通过后方可出库'}`)
  }

  return (
    <>
    <OpsPage
      eyebrow="STOCK TRANSFER · 申请 / 出库 / 在途 / 收货"
      title="库存调拨。"
      description="门店缺货时可发起店际或仓到店调拨；审批通过后才允许出库，收货复核批次与剩余效期。"
      date={<><span>本店范围</span><b>望江路店</b></>}
      actions={<>
        <button className="btn btn-ghost" onClick={() => showToast('在途调拨已刷新')}><Icon name="i-refresh" />刷新在途</button>
        <button className="btn btn-primary" onClick={() => setOpen(true)}><Icon name="i-plus" />发起调拨</button>
      </>}
      stats={[
        { label: '待审批', value: counts.pending, unit: '单', tone: 'warn' },
        { label: '待出库', value: counts.ready, unit: '单' },
        { label: '在途', value: counts.transit, unit: '单', tone: 'warn' },
        { label: '本周已收货', value: counts.done, unit: '单', tone: 'green' },
      ]}
      side={<>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>02</em>调拨规则</div></div></div>
          <div className="panel-body"><div className="rule-list">
            <div className="rule-item"><em>01</em><span><b>可用量：</b>调出数量不得超过在库减锁定。</span></div>
            <div className="rule-item"><em>02</em><span><b>效期：</b>冻品剩余效期不少于 7 天，鲜果不少于 3 天。</span></div>
            <div className="rule-item"><em>03</em><span><b>授权：</b>跨店调拨由调出店长审批，申请人不得自批。</span></div>
            <div className="rule-item"><em>04</em><span><b>签收：</b>实收与调出不一致时登记差异并冻结批次。</span></div>
          </div></div>
        </section>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>03</em>在途节点</div></div></div>
          <div className="panel-body"><Timeline items={transfers.filter((item) => item.status !== '已完成').slice(0, 3).map((item) => ({ title: `${item.no} · ${item.status}`, sub: `${item.name} ${item.qty} ${item.unit} · ${item.from} → ${item.to} · ${item.time}`, pending: item.status === '待审批' }))} /></div>
        </section>
      </>}
    >
      <section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>01</em>调拨单据</div><div className="panel-sub">跨店调拨需双方确认 · 可用量不足不可提交</div></div></div>
        <div className="table-wrap">
          <table className="data-table compact-table">
            <thead><tr><th>调拨单 / 商品</th><th>调出 → 调入</th><th>数量</th><th>效期</th><th>状态</th><th style={{ textAlign: 'right' }}>操作</th></tr></thead>
            <tbody>{transfers.map((item) => (
              <tr key={item.id}>
                <td><div className="table-prod"><span className="thumb" style={{ background: '#E8EEDC' }}><Icon name="i-transfer" /></span><div><b>{item.name}</b><span>{item.no} · {item.batch}</span></div></div></td>
                <td>{item.from}<span className="sub">→ {item.to}</span></td>
                <td><span className="num">{item.qty}</span> {item.unit}</td>
                <td><span className={`remain-badge ${item.remain < 3 ? 'critical' : ''}`}>{item.remain} 天</span></td>
                <td><span className={`tag ${item.status === '已完成' ? 'tag-green' : item.status === '在途' ? 'tag-soft' : 'tag-amber'}`}>{item.status}</span></td>
                <td><div className="row-actions">{item.status === '待出库' ? <button className="action-link" onClick={async () => { await advanceTransfer(item.id, 'ship'); showToast(`调拨单 ${item.no} 已出库，进入在途`) }}>确认出库</button> : item.status === '在途' ? <button className="action-link" onClick={async () => { await advanceTransfer(item.id, 'receive'); showToast(`调拨单 ${item.no} 已收货完成`) }}>确认收货</button> : <button className="action-link" onClick={() => showToast(`${item.no} · ${item.status} · 申请人 ${item.applicant}`)}>明细</button>}</div></td>
              </tr>
            ))}</tbody>
          </table>
          <div className="table-foot"><span>出库扣减在库，在途不重复计入可售量</span><span>批次与验收单全程绑定</span></div>
        </div>
      </section>
    </OpsPage>

    {open ? (
      <ModalShell onClose={() => setOpen(false)}>
        <ModalHead kicker="TRANSFER REQUEST" title="发起库存调拨" sub="提交后进入调出店审批，不立即扣减库存。" onClose={() => setOpen(false)} />
        <div className="modal-body">
          <div className="form-grid">
            <label><span className="field-label">调出批次</span><select className="field" value={inventoryId} onChange={(e) => setInventoryId(e.target.value)}>{availableItems.map((item) => <option key={item.id} value={item.id}>{item.name} · {item.batch}</option>)}</select></label>
            <label><span className="field-label">调入门店</span><select className="field" value={to} onChange={(e) => setTo(e.target.value)}><option>玉林路店</option><option>春熙路店</option><option>中心仓 · 双流冷链</option></select></label>
            <label><span className="field-label">调拨数量</span><input className="field" type="number" min={0} value={qty} onChange={(e) => setQty(Number(e.target.value))} /></label>
            <label><span className="field-label">当前可用量</span><input className="field" readOnly value={`${available} ${selected?.unit ?? ''}`} /></label>
            <label className="full"><span className="field-label">调拨原因</span><textarea className="field" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="选填：门店缺货 / 门店间平衡" /></label>
          </div>
          {error ? <span className="field-err">{error}</span> : null}
          <div className="notice soft"><Icon name="i-info" /><span>鲜果剩余效期少于 3 天不可调拨；审批通过后由仓管确认出库。</span></div>
        </div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setOpen(false)}>取消</button><button className="btn btn-primary" onClick={submit}>提交调拨申请</button></ModalFoot>
      </ModalShell>
    ) : null}
    </>
  )
}
