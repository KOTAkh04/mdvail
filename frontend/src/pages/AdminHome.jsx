import { useState } from 'react'
import { api } from '../api.js'
import { useData } from '../useData.js'
import Chart from '../components/Chart.jsx'
import Stat from '../components/Stat.jsx'

export default function AdminHome() {
  const [days, setDays] = useState(30)
  const { data: s } = useData(`/admin/stats?days=${days}`)
  const { data: therapists, reload } = useData('/admin/therapists')
  const [metric, setMetric] = useState('activeUsers')
  const verify = async (id, v) => { await api(`/admin/therapists/${id}/verify?verified=${v}`, { method: 'POST' }); reload() }

  if (!s) return <p className="muted center">Loading...</p>
  const f = s.funnel
  const METRICS = { activeUsers: 'Active people', checkIns: 'Check-ins', bookings: 'Bookings', signups: 'Sign-ups' }
  return (
    <div className="page">
      <div className="row spread">
        <h1>Platform</h1>
        <div className="segmented" role="group" aria-label="Time range">
          {[7, 30, 90].map((d) => <button key={d} className={d === days ? 'on' : ''} onClick={() => setDays(d)}>{d} days</button>)}
        </div>
      </div>
      <div className="grid4">
        <Stat label="Members" value={s.users.members} hint={`${s.users.organizations} organizations`} />
        <Stat label="Daily / weekly / monthly active" value={`${s.users.dau} / ${s.users.wau} / ${s.users.mau}`} />
        <Stat label="Check-ins" value={s.checkIns.total} hint={`${s.checkIns.avgPerPerson} per person`} />
        <Stat label="Recommendation → booking" value={f.recommendationToBookingPct != null ? `${f.recommendationToBookingPct}%` : null} hint={`${f.bookingsFromRecommendation} of ${f.therapyRecommendations}`} />
        <Stat label="Sessions completed" value={f.sessionsByStatus.COMPLETED} hint={`${f.bookingsTotal} booked`} />
        <Stat label="Crisis escalations" value={s.safety.crisisEscalationsTotal} hint={`${s.safety.crisisEscalationsInWindow} in last ${days} days`} />
        <Stat label="Avg wellbeing change" value={s.outcomes.avgWellbeingChange != null ? `${s.outcomes.avgWellbeingChange > 0 ? '+' : ''}${s.outcomes.avgWellbeingChange}` : null} hint={`${s.outcomes.peopleWithTwoPlusCheckIns} people with 2+ check-ins`} />
        <Stat label="People who improved" value={s.outcomes.improvedPct != null ? `${s.outcomes.improvedPct}%` : null} />
      </div>

      <div className="card">
        <div className="segmented" role="group" aria-label="Metric">
          {Object.entries(METRICS).map(([k, v]) => <button key={k} className={k === metric ? 'on' : ''} onClick={() => setMetric(k)}>{v}</button>)}
        </div>
        <Chart kind="bar" title={`${METRICS[metric]} per day`} points={s.daily.map((d) => ({ label: d.date.slice(5), value: d[metric] }))} />
      </div>

      <div className="grid2">
        <div className="card">
          <h2>Recommendations</h2>
          <table className="table"><tbody>{Object.entries(s.checkIns.byRecommendation).map(([k, v]) => <tr key={k}><td>{k.replace('_', ' ').toLowerCase()}</td><td>{v}</td></tr>)}</tbody></table>
          <p className="small muted">Analyzer used in window: {Object.entries(s.checkIns.byAnalyzerInWindow).map(([k, v]) => `${k} ${v}`).join(', ') || '—'}</p>
        </div>
        <div className="card">
          <h2>Therapists</h2>
          <table className="table small">
            <tbody>
              {therapists?.map((t) => (
                <tr key={t.id}>
                  <td><strong>{t.name}</strong><div className="muted">{t.email} · reg. {t.licenseNumber}</div></td>
                  <td>{t.verified ? <span className="badge s-CONFIRMED">verified</span> : <span className="badge">pending</span>}</td>
                  <td><button className="linklike" onClick={() => verify(t.id, !t.verified)}>{t.verified ? 'Unverify' : 'Verify'}</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
