import { useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { OpsPage, Timeline } from '@/components/OpsPage'
import { PRODUCTS } from '@/data/mock'
import { tint } from '@/lib/catalog'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'

const money = (value: number) => value.toFixed(2)

export default function PickupPage() {
  const reservations = useOperationsStore((s) => s.reservations)
  const createReservation = useOperationsStore((s) => s.createReservation)
  const notifyReservation = useOperationsStore((s) => s.notifyReservation)
  const verifyReservation = useOperationsStore((s) => s.verifyReservation)
  const members = useAppStore((s) => s.members)
  const showToast = useAppStore((s) => s.showToast)

  const [newOpen, setNewOpen] = useState(false)
  const [productId, setProductId] = useState(PRODUCTS[0].id)
  const [memberId, setMemberId] = useState(members[0]?.id ?? '')
  const [qty, setQty] = useState(1)
  const [deposit, setDeposit] = useState(10)
  const [pickup, setPickup] = useState('今日 18:00')
  const [quickCode, setQuickCode] = useState('')
  const [error, setError] = useState('')

  const product = PRODUCTS.find((item) => item.id === productId) ?? PRODUCTS[0]
  const member = members.find((item) => item.id === memberId) ?? members[0]
  const total = Math.round(product.price * qty * 100) / 100
  const counts = useMemo(() => ({
    waiting: reservations.filter((item) => item.status === '待到货').length,
    ready: reservations.filter((item) => item.status === '待自提').length,
    done: reservations.filter((item) => item.status === '已核销').length,
    deposit: reservations.filter((item) => item.status === '待自提').reduce((sum, item) => sum + item.deposit, 0),
  }), [reservations])

  const submitReservation = async () => {
    if (!member || qty <= 0 || !pickup.trim()) {
      setError('请完整填写商品、会员、数量与取货时间')
      return
    }
    if (deposit < 0 || deposit > total) {
      setError('定金不能超过商品合计')
      return
    }
    const created = await createReservation({
      name: product.name,
      icon: product.icon,
      member: member.name,
      phone: member.mask,
      qty,
      pickup: pickup.trim(),
      deposit,
      total,
      status: product.stock.startsWith('0') ? '待到货' : '待自提',
    })
    setNewOpen(false)
    setError('')
    showToast(`预订成功，取货码 ${created.code}，定金 ¥${money(created.deposit)}`)
  }

  const verifyQuick = async () => {
    const target = reservations.find((item) => item.code === quickCode.trim() && item.status === '待自提')
    if (!target) {
      showToast('取货码无效或订单不是待自提状态', true)
      return
    }
    const updated = await verifyReservation(target.id, quickCode.trim())
    if (!updated) {
      showToast('核销失败，请重新核对取货码', true)
      return
    }
    setQuickCode('')
    showToast(`${updated.member} 已取货，尾款 ¥${money(Math.max(0, updated.total - updated.deposit))} 已结清`)
  }

  return (
    <>
    <OpsPage
      eyebrow="RESERVATION · 预订 / 到货 / 核销"
      title="预订自提。"
      description="支持现货预订与缺货预订；收定金后生成取货码，到货通知与自提核销均可追溯。"
      date={<><span>待自提</span><b>{counts.ready} 单</b></>}
      actions={<>
        <button className="btn btn-ghost" onClick={() => showToast('已向全部到货预订发送取货通知')}><Icon name="i-clock" />批量通知</button>
        <button className="btn btn-primary" onClick={() => setNewOpen(true)}><Icon name="i-plus" />新建预订</button>
      </>}
      stats={[
        { label: '待到货', value: counts.waiting, unit: '单', tone: 'warn' },
        { label: '待自提', value: counts.ready, unit: '单' },
        { label: '今日已核销', value: counts.done, unit: '单', tone: 'green' },
        { label: '预收定金', value: `¥${money(counts.deposit)}`, unit: '待核销', tone: 'warn' },
      ]}
      side={<>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>02</em>快速核销</div><div className="panel-sub">输入顾客出示的 6 位取货码</div></div></div>
          <div className="panel-body">
            <label className="field-label">取货码</label>
            <div className="code-verify">
              <input className="field" maxLength={6} inputMode="numeric" placeholder="例如 682913" value={quickCode} onChange={(e) => setQuickCode(e.target.value.replace(/\D/g, ''))} />
              <button className="btn btn-primary" onClick={verifyQuick}>核销</button>
            </div>
            <div className="notice soft"><Icon name="i-info" /><span>核销失败不会改变订单或库存；成功后自动结清尾款。</span></div>
          </div>
        </section>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>03</em>今日取货</div></div></div>
          <div className="panel-body">
            <Timeline items={reservations.slice(0, 4).map((item) => ({ title: `${item.name} · ${item.status}`, sub: `${item.member} · ${item.pickup}${item.time ? ` · ${item.time}` : ''}`, pending: item.status !== '已核销' }))} />
          </div>
        </section>
      </>}
    >
      <section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>01</em>预订单</div><div className="panel-sub">取货码仅展示给顾客与核销员</div></div></div>
        <div className="table-wrap">
          <table className="data-table compact-table">
            <thead><tr><th>预订单 / 商品</th><th>会员</th><th>取货时间</th><th>定金 / 尾款</th><th>状态</th><th style={{ textAlign: 'right' }}>操作</th></tr></thead>
            <tbody>{reservations.map((item) => (
              <tr key={item.id}>
                <td><div className="table-prod"><span className="thumb" style={{ background: tint(item.icon) }}><Icon name={`fruit-${item.icon}`} /></span><div><b>{item.name} ×{item.qty}</b><span>{item.no} · {item.time}</span></div></div></td>
                <td>{item.member}<span className="sub">{item.phone}</span></td>
                <td>{item.pickup}</td>
                <td><span className="num">¥{money(item.deposit)}</span><span className="sub">尾款 ¥{money(Math.max(0, item.total - item.deposit))}</span></td>
                <td><span className={`tag ${item.status === '已核销' ? 'tag-green' : item.status === '待到货' ? 'tag-amber' : 'tag-soft'}`}>{item.status}</span>{item.status === '待自提' ? <span className="sub">取货码 {item.code}</span> : null}</td>
                <td><div className="row-actions">{item.status === '待到货' ? <button className="action-link" onClick={async () => { await notifyReservation(item.id); showToast(`已通知 ${item.member}：商品到货`) }}>到货通知</button> : item.status === '待自提' ? <button className="action-link" onClick={() => setQuickCode(item.code)}>核销取货</button> : <button className="action-link" onClick={() => showToast(`${item.no} · 已完成自提核销`)}>凭证</button>}</div></td>
              </tr>
            ))}</tbody>
          </table>
          <div className="table-foot"><span>缺货预订不锁定库存，到货后再分配批次</span><span>核销成功后扣减可售批次</span></div>
        </div>
      </section>
    </OpsPage>

    {newOpen ? (
      <ModalShell onClose={() => setNewOpen(false)}>
        <ModalHead kicker="NEW RESERVATION" title="新建预订自提" sub="缺货商品可先预订，到货后通知顾客并生成取货码。" onClose={() => setNewOpen(false)} />
        <div className="modal-body">
          <div className="form-grid">
            <label><span className="field-label">预订商品</span><select className="field" value={productId} onChange={(e) => setProductId(e.target.value)}>{PRODUCTS.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
            <label><span className="field-label">会员</span><select className="field" value={memberId} onChange={(e) => setMemberId(e.target.value)}>{members.map((item) => <option key={item.id} value={item.id}>{item.name} · {item.mask}</option>)}</select></label>
            <label><span className="field-label">数量</span><input className="field" type="number" min={1} value={qty} onChange={(e) => setQty(Number(e.target.value))} /></label>
            <label><span className="field-label">预收定金</span><input className="field" type="number" min={0} step="0.01" value={deposit} onChange={(e) => setDeposit(Number(e.target.value))} /></label>
            <label><span className="field-label">预计取货</span><input className="field" value={pickup} onChange={(e) => setPickup(e.target.value)} /></label>
            <label><span className="field-label">商品合计</span><input className="field" readOnly value={`¥${money(total)}`} /></label>
            <label className="full"><span className="field-label">库存判断</span><input className="field" readOnly value={product.stock.startsWith('0') ? '当前缺货 · 转为待到货预订' : '现货充足 · 支付后待自提'} /></label>
          </div>
          {error ? <span className="field-err">{error}</span> : null}
        </div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setNewOpen(false)}>取消</button><button className="btn btn-primary" onClick={submitReservation}>确认预订</button></ModalFoot>
      </ModalShell>
    ) : null}
    </>
  )
}
