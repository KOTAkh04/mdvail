import { useState } from 'react'

/**
 * Single-series line or bar chart in SVG with hover tooltip and a table view.
 * points: [{ label, value }] where value may be null (gap / withheld).
 */
export default function Chart({ points, kind = 'line', yMax, unit = '', title, height = 180 }) {
  const [hover, setHover] = useState(null)
  const [table, setTable] = useState(false)
  const W = 640, H = height, padL = 36, padR = 12, padT = 12, padB = 26
  const values = points.map((p) => p.value).filter((v) => v != null)
  const raw = yMax ?? Math.max(1, ...values)
  const max = yMax ?? (raw <= 4 ? 4 : Math.ceil(raw / 4) * 4) // keeps tick labels whole numbers
  const n = points.length
  const step = (W - padL - padR) / Math.max(1, n)
  const x = (i) => padL + step * i + step / 2
  const y = (v) => padT + (H - padT - padB) * (1 - v / max)
  const ticks = [0, max / 2, max].map((t) => Math.round(t))
  const labelEvery = Math.ceil(n / 8)

  const segments = []
  let cur = []
  points.forEach((p, i) => {
    if (p.value == null) { if (cur.length) segments.push(cur); cur = [] } else cur.push(`${x(i)},${y(p.value)}`)
  })
  if (cur.length) segments.push(cur)

  return (
    <figure className="chart">
      <div className="chart-head">
        {title && <figcaption>{title}</figcaption>}
        <button className="linklike small" onClick={() => setTable(!table)}>{table ? 'Show chart' : 'Show table'}</button>
      </div>
      {table ? (
        <table className="table small">
          <thead><tr><th>Date</th><th>Value</th></tr></thead>
          <tbody>{points.map((p) => <tr key={p.label}><td>{p.label}</td><td>{p.value ?? 'withheld'}{p.value != null ? unit : ''}</td></tr>)}</tbody>
        </table>
      ) : values.length === 0 ? (
        <p className="muted small">No data yet.</p>
      ) : (
        <div className="chart-wrap">
          <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label={title} onMouseLeave={() => setHover(null)}>
            {ticks.map((t) => (
              <g key={t}>
                <line x1={padL} x2={W - padR} y1={y(t)} y2={y(t)} className="grid" />
                <text x={padL - 6} y={y(t) + 4} className="axis" textAnchor="end">{t}</text>
              </g>
            ))}
            {points.map((p, i) => i % labelEvery === 0 && (
              <text key={p.label} x={x(i)} y={H - 6} className="axis" textAnchor="middle">{p.label}</text>
            ))}
            {kind === 'bar'
              ? points.map((p, i) => p.value != null && p.value > 0 && (
                  <rect key={i} x={x(i) - Math.min(step * 0.35, 14)} width={Math.min(step * 0.7, 28)} y={y(p.value)}
                        height={Math.max(0, y(0) - y(p.value))} rx="3" className={`bar ${hover === i ? 'on' : ''}`} />
                ))
              : segments.map((s, i) => <polyline key={i} points={s.join(' ')} className="line" />)}
            {kind === 'line' && points.map((p, i) => p.value != null && (
              <circle key={i} cx={x(i)} cy={y(p.value)} r={hover === i ? 5 : 4} className="dot" />
            ))}
            {points.map((p, i) => (
              <rect key={`hit${i}`} x={x(i) - step / 2} width={step} y={padT} height={H - padT - padB} fill="transparent"
                    onMouseEnter={() => setHover(i)} />
            ))}
            {hover != null && <line x1={x(hover)} x2={x(hover)} y1={padT} y2={H - padB} className="crosshair" />}
          </svg>
          {hover != null && (
            <div className="tooltip" style={{ left: `${(x(hover) / W) * 100}%` }}>
              <strong>{points[hover].value ?? 'withheld'}{points[hover].value != null ? unit : ''}</strong>
              <span>{points[hover].label}</span>
            </div>
          )}
        </div>
      )}
    </figure>
  )
}
