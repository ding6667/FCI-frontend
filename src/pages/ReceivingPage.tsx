import { useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { OpsPage, Timeline } from '@/components/OpsPage'
import { PRODUCTS } from '@/data/mock'
import { tint } from '@/lib/catalog'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'
import type { Receiving } from '@/types'

export default function ReceivingPage() {
  const receiving = useOperationsStore((s) => s.receiving)
  const receivingLogs = useOperationsStore((s) => s.receivingLogs)
  const createReceiving = useOperationsStore((s) => s.createReceiving)
  const confirmReceiving = useOperationsStore((s) => s.confirmReceiving)
  const showToast = useAppStore((s) => s.showToast)

  const [newOpen, setNewOpen] = useState(false)
  const [selected, setSelected] = useState<Receiving | null>(null)
  const [productId, setProductId] = useState(PRODUCTS[0].id)
  const [ordered, setOrdered] = useState(20)
  const [supplier, setSupplier] = useState('成都鲜丰果蔬合作社')
  const [gross, setGross] = useState(0)
  const [tare, setTare] = useState(0)
  const [deduction, setDeduction] = useState(0)
  const [cert, setCert] = useState(false)
  const [overConfirm, setOverConfirm] = useState(false)
  const [error, setError] = useState('')

  const counts = useMemo(() => ({
    pending: receiving.filter((item) => item.status === '待验收').length,
    done: receiving.filter((item) => item.status === '已入库').length,
    missing: receiving.filter((item) => item.status === '待验收' && !item.cert).length,
  }), [receiving])

  const openAcceptance = (item: Receiving) => {
    const done = item.status !== '待验收'
    setSelected(item)
    setGross(done ? item.actual ?? item.ordered : item.ordered + (item.unit === 'kg' ? 1.8 : 0.8))
    setTare(item.unit === 'kg' ? 1.2 : 0.4)
    setDeduction(item.unit === 'kg' ? 0.6 : 0.2)
    setCert(item.cert)
    setOverConfirm(false)
    setError('')
  }

  const net = Math.round((gross - tare - deduction) * 1000) / 1000
  const over = Boolean(selected && net > selected.ordered)

  const register = async () => {
    const product = PRODUCTS.find((item) => item.id === productId)
    if (!product || ordered <= 0 || !supplier.trim()) {
      showToast('请填写商品、大于 0 的数量与供应商', true)
      return
    }
    const created = await createReceiving({
      name: product.name,
      icon: product.icon,
      supplier: supplier.trim(),
      ordered,
      unit: product.loose ? 'kg' : '盒',
      batch: product.batch,
    })
    setNewOpen(false)
    openAcceptance(created)
  }

  const submitAcceptance = async () => {
    if (!selected) return
    if (selected.temp < 0 || selected.temp > 4) {
      await confirmReceiving(selected.id, net)
      setSelected(null)
      showToast('温度异常，已拒绝入库并记录', true)
      return
    }
    if (!cert) {
      setError('检疫 / 检测证明不齐全，不得入库')
      return
    }
    if (net <= 0 || tare < 0 || deduction < 0) {
      setError('毛重、皮重与扣重计算异常，请复秤')
      return
    }
    if (over && !overConfirm) {
      setError('实收超过预约量，请先勾选超量确认')
      return
    }
    const updated = await confirmReceiving(selected.id, net)
    setSelected(null)
    showToast(`${selected.name} 已入库 ${net} ${selected.unit}，批次 ${updated?.batch ?? selected.batch} 已生成`)
  }

  return (
    <>
    <OpsPage
      eyebrow="RECEIVING · 索证 / 净重 / 批次"
      title="到货验收。"
      description="先核验供应商资质与检疫证明，再按毛重、皮重、扣重计算净重；验收合格才生成可售批次。"
      date={<><span>今日到仓</span><b>3 车次</b></>}
      actions={<>
        <button className="btn btn-ghost" onClick={() => showToast('已刷新采购到货预报')}><Icon name="i-refresh" />刷新预报</button>
        <button className="btn btn-primary" onClick={() => setNewOpen(true)}><Icon name="i-plus" />到货登记</button>
      </>}
      stats={[
        { label: '待验收', value: counts.pending, unit: '车', tone: 'warn' },
        { label: '今日已入库', value: counts.done, unit: '车', tone: 'green' },
        { label: '索证异常', value: counts.missing, unit: '车', tone: 'red' },
        { label: '冷链温度合格率', value: 100, unit: '%' },
      ]}
      side={<>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>02</em>验收闸门</div><div className="panel-sub">任一强制项不通过即拒收</div></div></div>
          <div className="panel-body check-list">
            <div className="check-row"><b>供应商营业执照</b><span className="doc-chip ok">有效</span></div>
            <div className="check-row"><b>食品经营许可证</b><span className="doc-chip ok">有效</span></div>
            <div className="check-row"><b>本批次检疫 / 检测证明</b><span className="doc-chip bad">重点核验</span></div>
            <div className="check-row"><b>冷链温度</b><span className="temp-reading">2.8℃ · 合格</span></div>
            <div className="check-row"><b>到货数量</b><span>超预约量需确认</span></div>
            <div className="check-row"><b>剩余效期</b><span>低于标准拒绝入库</span></div>
          </div>
        </section>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>03</em>最近验收</div></div></div>
          <div className="panel-body"><Timeline items={receivingLogs.slice(0, 5).map((item) => ({ title: item.title, sub: `${item.time} · ${item.by}` }))} /></div>
        </section>
      </>}
    >
      <section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>01</em>到货预报与验收单</div><div className="panel-sub">按预约到仓时间排序 · 净重 = 毛重 − 皮重 − 合理扣重</div></div><span className="status-pill"><span className="dot" />采购单据已同步</span></div>
        <div className="table-wrap">
          <table className="data-table compact-table">
            <thead><tr><th>到货车次 / 商品</th><th>供应商</th><th>预约量</th><th>索证 / 温控</th><th>状态</th><th style={{ textAlign: 'right' }}>操作</th></tr></thead>
            <tbody>{[...receiving].sort((a, b) => a.eta.localeCompare(b.eta)).map((item) => (
              <tr key={item.id}>
                <td><div className="table-prod"><span className="thumb" style={{ background: tint(item.icon) }}><Icon name={`fruit-${item.icon}`} /></span><div><b>{item.name}</b><span>{item.no} · {item.eta}</span></div></div></td>
                <td>{item.supplier}</td>
                <td><span className="num">{item.ordered}</span> {item.unit}</td>
                <td><span className={`doc-chip ${item.cert ? 'ok' : 'bad'}`}>{item.cert ? '索证齐全' : '证明缺失'}</span><span className={`temp-reading ${item.temp > 4 || item.temp < 0 ? 'bad' : ''}`} style={{ marginLeft: 5 }}>{item.temp}℃</span></td>
                <td><span className={`tag ${item.status === '已入库' ? 'tag-green' : item.status === '已拒绝' ? 'tag-red' : 'tag-amber'}`}>{item.status}</span></td>
                <td><button className="action-link" onClick={() => openAcceptance(item)}>{item.status === '待验收' ? '验收' : '查看'}</button></td>
              </tr>
            ))}</tbody>
          </table>
          <div className="table-foot"><span>共 {receiving.length} 车次</span><span>验收记录与批次绑定，保留 ≥ 3 年</span></div>
        </div>
      </section>
    </OpsPage>

    {newOpen ? (
      <ModalShell onClose={() => setNewOpen(false)}>
        <ModalHead kicker="ARRIVAL REGISTER" title="到货登记" sub="登记未在采购预报中的到货车次，再进入验收。" onClose={() => setNewOpen(false)} />
        <div className="modal-body">
          <div className="form-grid">
            <label><span className="field-label">商品</span><select className="field" value={productId} onChange={(e) => setProductId(e.target.value)}>{PRODUCTS.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
            <label><span className="field-label">预约数量</span><input className="field" type="number" min={0} value={ordered} onChange={(e) => setOrdered(Number(e.target.value))} /></label>
            <label className="full"><span className="field-label">供应商</span><input className="field" value={supplier} onChange={(e) => setSupplier(e.target.value)} /></label>
          </div>
        </div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setNewOpen(false)}>取消</button><button className="btn btn-primary" onClick={register}>登记并验收</button></ModalFoot>
      </ModalShell>
    ) : null}

    {selected ? (
      <ModalShell onClose={() => setSelected(null)}>
        <ModalHead kicker={`RECEIVING · ${selected.no}`} title={`到货验收 · ${selected.name}`} sub={`${selected.supplier} · 预约 ${selected.ordered} ${selected.unit} · 到仓 ${selected.eta}`} onClose={() => setSelected(null)} />
        <div className="modal-body">
          <div className="check-list">
            <div className="check-row"><b>营业执照 / 食品经营许可证</b><span className="doc-chip ok">已核验有效</span></div>
            <div className="check-row"><b>本批次检疫 / 检测证明</b>{selected.status === '待验收' ? <button className={`check-box ${cert ? 'on' : ''}`} onClick={() => setCert((value) => !value)} aria-label="核验检疫证明"><Icon name="i-check" /></button> : <span className={`doc-chip ${selected.cert ? 'ok' : 'bad'}`}>{selected.cert ? '已核验' : '缺失'}</span>}</div>
            <div className="check-row"><b>到货温度</b><span className={`temp-reading ${selected.temp > 4 || selected.temp < 0 ? 'bad' : ''}`}>{selected.temp}℃ · {selected.temp >= 0 && selected.temp <= 4 ? '合格' : '异常'}</span></div>
          </div>
          <div className="form-grid" style={{ marginTop: 12 }}>
            <label><span className="field-label">预约数量</span><input className="field" readOnly value={selected.ordered} /></label>
            <label><span className="field-label">单位</span><input className="field" readOnly value={selected.unit} /></label>
            <label><span className="field-label">毛重</span><input className="field" type="number" step="0.001" value={gross} readOnly={selected.status !== '待验收'} onChange={(e) => setGross(Number(e.target.value))} /></label>
            <label><span className="field-label">皮重</span><input className="field" type="number" step="0.001" value={tare} readOnly={selected.status !== '待验收'} onChange={(e) => setTare(Number(e.target.value))} /></label>
            <label><span className="field-label">合理扣重</span><input className="field" type="number" step="0.001" value={deduction} readOnly={selected.status !== '待验收'} onChange={(e) => setDeduction(Number(e.target.value))} /></label>
            <label><span className="field-label">验收净重</span><input className="field" readOnly value={net.toFixed(3)} /></label>
          </div>
          {over && selected.status === '待验收' ? <button className="check-row" style={{ width: '100%', textAlign: 'left', marginTop: 10 }} onClick={() => setOverConfirm((value) => !value)}><b>确认超预约量到货</b><span>已核对采购单与供应商随货单</span><span className={`check-box ${overConfirm ? 'on' : ''}`}><Icon name="i-check" /></span></button> : null}
          {error ? <span className="field-err">{error}</span> : null}
          <div className={`notice ${over ? 'amber' : 'green'}`}><Icon name={over ? 'i-warn' : 'i-check'} /><span>{over ? `实收净重超出预约量 ${(net - selected.ordered).toFixed(3)}，需值班经理确认。` : '净重与数量校验通过；仍需满足索证、温度和效期要求。'}</span></div>
          <div className="notice soft"><Icon name="i-info" /><span>合格入库后生成批次 {selected.batch}，同步验收单、供应商凭证与批次库存。</span></div>
        </div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setSelected(null)}>{selected.status === '待验收' ? '取消' : '关闭'}</button>{selected.status === '待验收' ? <button className="btn btn-primary" onClick={submitAcceptance}>确认验收结果</button> : null}</ModalFoot>
      </ModalShell>
    ) : null}
    </>
  )
}
