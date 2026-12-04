import type { ReactNode } from 'react'

export interface OpsStat {
  label: string
  value: ReactNode
  unit?: string
  tone?: 'green' | 'warn' | 'red'
}

interface OpsPageProps {
  eyebrow: string
  title: string
  description: string
  date?: ReactNode
  actions?: ReactNode
  stats?: OpsStat[]
  children: ReactNode
  side?: ReactNode
  equal?: boolean
}

export function OpsPage({ eyebrow, title, description, date, actions, stats, children, side, equal }: OpsPageProps) {
  return (
    <section className="page active">
      <div className="page-head">
        <div>
          <p className="eyebrow">{eyebrow}</p>
          <h1 className="page-title">{title}</h1>
          <p className="page-desc">{description}</p>
        </div>
        <div className="page-actions">
          {date ? <div className="page-date">{date}</div> : null}
          {actions}
        </div>
      </div>

      {stats?.length ? (
        <div className="ops-stat-grid">
          {stats.map((stat) => (
            <div className={`ops-stat ${stat.tone ?? ''}`} key={stat.label}>
              <span>{stat.label}</span>
              <b>{stat.value}{stat.unit ? <small>{stat.unit}</small> : null}</b>
            </div>
          ))}
        </div>
      ) : null}

      <div className={`ops-grid ${equal ? 'equal' : ''}`}>
        <div>{children}</div>
        {side ? <aside className="side-stack">{side}</aside> : null}
      </div>
    </section>
  )
}

export function Timeline({ items }: { items: { title: string; sub: string; pending?: boolean }[] }) {
  return (
    <div className="timeline">
      {items.map((item, index) => (
        <div className={`timeline-item ${item.pending ? 'pending' : ''}`} key={`${item.title}-${index}`}>
          <b>{item.title}</b>
          <span>{item.sub}</span>
        </div>
      ))}
    </div>
  )
}
