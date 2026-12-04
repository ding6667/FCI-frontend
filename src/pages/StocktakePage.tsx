import { useMemo, useState } from 'react'
import { Icon } from '@/components/Icon'
import { ModalFoot, ModalHead, ModalShell } from '@/components/ModalShell'
import { OpsPage } from '@/components/OpsPage'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'
import type { Stocktake, StocktakeRow } from '@/types'

const formatQty = (value: number) => Number.isInteger(value) ? String(value) : value.toFixed(1)

export default function StocktakePage() {
  const stocktakes = useOperationsStore((s) => s.stocktakes)
  const createStocktake = useOperationsStore((s) => s.createStocktake)
  const submitStocktake = useOperationsStore((s) => s.submitStocktake)
  const inventory = useAppStore((s) => s.inventory)
  const employee = useAppStore((s) => s.employee)
  const showToast = useAppStore((s) => s.showToast)

  const [createOpen, setCreateOpen] = useState(false)
  const [inventoryId, setInventoryId] = useState(inventory[0]?.id ?? '')
  const [type, setType] = useState('循环盘')
  const [selected, setSelected] = useState<Stocktake | null>(null)
  const [rows, setRows] = useState<StocktakeRow[]>([])
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')

  const counts = useMemo(() => ({
    running: stocktakes.filter((item) => item.status === '进行中').length,
    recount: stocktakes.filter((item) => item.status === '待复盘').length,
    approval: stocktakes.filter((item) => item.status === '待审批').length,
  }), [stocktakes])

  const rowsFor = (task: Stocktake): StocktakeRow[] => {
    if (task.rows) return task.rows.map((row) => ({ ...row }))
    const items = task.id === 'st2'
      ? inventory.filter((item) => item.id === 'i9')
      : inventory.filter((item) => ['草莓', '车厘子', '蓝莓', '阳光玫瑰'].some((keyword) => item.name.includes(keyword))).slice(0, 4)
    const rows = items.length ? items : inventory.slice(0, 1)
    return rows.map((item) => ({
      inventoryId: item.id,
      snapshot: item.onHand,
      actual: task.status === '进行中' ? null : item.onHand,
      recount: task.id === 'st2' ? item.onHand + 2 : null,
    }))
  }

  const openWork = (task: Stocktake) => {
    setSelected(task)
    setRows(rowsFor(task))
    setReason(task.reason ?? '')
    setError('')
  }

  const create = async () => {
    const item = inventory.find((row) => row.id === inventoryId)
    if (!item) return
    const created = await createStocktake({
      type,
      scope: `${item.name} · ${item.batch}`,
      rows: [{ inventoryId: item.id, snapshot: item.onHand, actual: null, recount: null }],
      applicant: employee.name || '当前员工',
    })
    setCreateOpen(false)
    openWork(created)
  }

  const rowDiff = (row: StocktakeRow) => {
    if (row.actual === null) return 0
    return Math.round(((row.recount ?? row.actual) - row.snapshot) * 100) / 100
  }

  const diff = Math.round(rows.reduce((sum, row) => sum + rowDiff(row), 0) * 100) / 100
  const needRecount = rows.some((row) => {
    const value = rowDiff(row)
    return Math.abs(value) > 2 && Math.abs(value) / Math.max(1, row.snapshot) > 0.02 && row.recount === null
  })

  const updateRow = (index: number, field: 'actual' | 'recount', value: string) => {
    setRows((current) => current.map((row, rowIndex) => rowIndex === index ? { ...row, [field]: value === '' ? null : Number(value) } : row))
  }

  const submit = async () => {
    if (!selected) return
    if (rows.some((row) => row.actual === null || row.actual < 0 || (row.recount !== null && row.recount < 0))) {
      setError('请填写大于等于 0 的实盘数量')
      return
    }
    if (needRecount) {
      setError('差异超过 2% 且 2 个单位，必须填写双人复盘数量')
      return
    }
    if (diff !== 0 && !reason.trim()) {
      setError('存在盘点差异，差异原因必填')
      return
    }
    const updated = await submitStocktake(selected.id, rows, reason.trim())
    setSelected(null)
    showToast(updated?.status === '已结案' ? '盘点完成，账实相符' : '盘点差异已提交调整审批，账面尚未修改')
  }

  return (
    <>
    <OpsPage
      eyebrow="STOCKTAKE · 全盘 / 循环盘 / 复盘"
      title="库存盘点。"
      description="按库位与批次逐项实盘；超差异阈值必须双人复盘，库存调整经审批后才能写入账面。"
      date={<><span>盘点日期</span><b>2026.11.03</b></>}
      actions={<>
        <button className="btn btn-ghost" onClick={() => showToast('PDA 盘点数据已同步')}><Icon name="i-refresh" />同步 PDA</button>
        <button className="btn btn-primary" onClick={() => setCreateOpen(true)}><Icon name="i-plus" />新建盘点</button>
      </>}
      stats={[
        { label: '进行中', value: counts.running, unit: '单', tone: 'warn' },
        { label: '待复盘', value: counts.recount, unit: '单', tone: 'warn' },
        { label: '待审批调整', value: counts.approval, unit: '单', tone: 'red' },
        { label: '账实相符率', value: 96.8, unit: '%', tone: 'green' },
      ]}
      side={<>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>02</em>差异分级</div></div></div>
          <div className="panel-body"><div className="metric-list">
            <div className="metric-row"><span>0 差异</span><b>自动结案</b></div>
            <div className="metric-row"><span>≤ 2% 且 ≤ 2 单位</span><b>记录原因</b></div>
            <div className="metric-row"><span>超阈值</span><b style={{ color: 'var(--orange)' }}>双人复盘</b></div>
            <div className="metric-row total"><span>调整入账</span><b>必须审批</b></div>
          </div></div>
        </section>
        <section className="panel ops-panel">
          <div className="panel-head"><div><div className="panel-title"><em>03</em>PDA 同步状态</div></div></div>
          <div className="panel-body">
            <div className="notice green"><Icon name="i-check" /><span>PDA-02 已同步 8 个批次，最近回传 10:01:36。</span></div>
            <div className="notice soft"><Icon name="i-info" /><span>离线扫码记录本地保留，恢复网络后按设备与任务号去重上传。</span></div>
          </div>
        </section>
      </>}
    >
      <section className="panel ops-panel">
        <div className="panel-head"><div><div className="panel-title"><em>01</em>盘点任务</div><div className="panel-sub">红色差异需填写原因，超过 2% 且 2 个单位需复盘</div></div></div>
        <div className="table-wrap">
          <table className="data-table compact-table">
            <thead><tr><th>盘点单</th><th>范围</th><th>进度</th><th>差异</th><th>状态</th><th style={{ textAlign: 'right' }}>操作</th></tr></thead>
            <tbody>{stocktakes.map((item) => (
              <tr key={item.id}>
                <td><b>{item.no}</b><span className="sub">{item.type}</span></td>
                <td>{item.scope}</td>
                <td><div className="progress-track"><i style={{ width: `${Math.round(item.done / item.total * 100)}%` }} /></div><span className="sub">{item.done} / {item.total} 批次</span></td>
                <td><span className={`num ${item.diff ? 'qty-warn' : 'qty-ok'}`}>{item.diff > 0 ? '+' : ''}{item.diff}</span></td>
                <td><span className={`tag ${item.status === '已结案' ? 'tag-green' : item.status === '待审批' ? 'tag-amber' : 'tag-soft'}`}>{item.status}</span></td>
                <td><button className="action-link" onClick={() => item.status === '进行中' || item.status === '待复盘' ? openWork(item) : showToast(`${item.no} · ${item.status}`)}>{item.status === '进行中' || item.status === '待复盘' ? '录入实盘' : '查看'}</button></td>
              </tr>
            ))}</tbody>
          </table>
          <div className="table-foot"><span>账面快照锁定，盘点期间出入库单独登记</span><span>调整审批通过后仅追加流水</span></div>
        </div>
      </section>
    </OpsPage>

    {createOpen ? (
      <ModalShell onClose={() => setCreateOpen(false)}>
        <ModalHead kicker="NEW STOCKTAKE" title="新建盘点任务" sub="选择需要实盘的批次，系统锁定当前账面快照。" onClose={() => setCreateOpen(false)} />
        <div className="modal-body"><div className="form-grid">
          <label><span className="field-label">盘点批次</span><select className="field" value={inventoryId} onChange={(e) => setInventoryId(e.target.value)}>{inventory.map((item) => <option key={item.id} value={item.id}>{item.name} · {item.batch}</option>)}</select></label>
          <label><span className="field-label">盘点方式</span><select className="field" value={type} onChange={(e) => setType(e.target.value)}><option>循环盘</option><option>全盘</option></select></label>
        </div></div>
        <ModalFoot><button className="btn btn-ghost" onClick={() => setCreateOpen(false)}>取消</button><button className="btn btn-primary" onClick={create}>创建并录入</button></ModalFoot>
      </ModalShell>
    ) : null}

    {selected ? (
      <ModalShell onClose={() => setSelected(null)} width="min(860px,100%)">
        <ModalHead kicker={`STOCKTAKE · ${selected.no}`} title={`${selected.type} · ${selected.scope}`} sub="账面快照已锁定；超阈值差异必须填写复盘数量。" onClose={() => setSelected(null)} />
        <div className="modal-body">
          <div className="pick-head" style={{ gridTemplateColumns: '1.4fr .8fr .8fr .8fr' }}><span>商品 / 批次</span><span>账面</span><span>实盘</span><span>复盘</span></div>
          <div className="pick-summary" style={{ marginTop: 0 }}>{rows.map((row, index) => {
            const item = inventory.find((entry) => entry.id === row.inventoryId)
            return <div className="pick-line" style={{ gridTemplateColumns: '1.4fr .8fr .8fr .8fr' }} key={row.inventoryId}>
              <div><span className="name">{item?.name}</span><span className="batch">{item?.batch} · {item?.unit}</span></div>
              <div className="num">{formatQty(row.snapshot)}</div>
              <div><input className="field" type="number" min={0} step="0.1" value={row.actual ?? ''} placeholder="实盘" onChange={(e) => updateRow(index, 'actual', e.target.value)} /></div>
              <div><input className="field" type="number" min={0} step="0.1" value={row.recount ?? ''} placeholder="复盘" onChange={(e) => updateRow(index, 'recount', e.target.value)} /></div>
            </div>
          })}</div>
          <div className="money-summary"><div className="money-row"><span>当前差异合计</span><b>{diff > 0 ? '+' : ''}{diff}</b></div><div className="metric-row total"><span>处理结果</span><b>{needRecount ? '需双人复盘' : diff ? '将提交调整审批' : '账实相符，可结案'}</b></div></div>
          <label className="field-label" style={{ marginTop: 10 }}>差异原因</label><textarea className="field" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="有差异时必填" />
          {error ? <span className="field-err">{error}</span> : null}
        </div>
        <ModalFoot note="超阈值：差异 > 2% 且 > 2 单位"><button className="btn btn-ghost" onClick={() => setSelected(null)}>稍后录入</button><button className="btn btn-primary" onClick={submit}>提交盘点</button></ModalFoot>
      </ModalShell>
    ) : null}
    </>
  )
}
