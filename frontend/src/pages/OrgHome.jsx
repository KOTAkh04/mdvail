import { useState } from 'react'
import { api } from '../api.js'
import { useData } from '../useData.js'
import Chart from '../components/Chart.jsx'
import Stat from '../components/Stat.jsx'

const inr = (n) => (n == null ? null : `₹${Number(n).toLocaleString('en-IN')}`)

export default function OrgHome() {
  const { data: s, reload } = useData('/org/stats')
  const [edit, setEdit] = useState(false)
  if (!s) return <p className="muted center">Loading...</p>
  const o = s.organization
  return (
    <div className="page">
      <h1>{o.name}</h1>
      <div className="card join">
        <div>
          <p className="muted small">Share this code with your people to join</p>
          <p className="code">{o.joinCode}</p>
          <p className="small">Joining link: <code>{window.location.origin}/join</code>{o.emailDomain && ` · only @${o.emailDomain} emails`}</p>
        </div>
        <button className="btn ghost small" onClick={() => setEdit(!edit)}>Allowance settings</button>
      </div>
      {edit && <Settings o={o} onSaved={() => { setEdit(false); reload() }} />}

      <p className="notice small">Everything here is anonymous. Any number based on fewer than {s.minGroupSize} people is hidden (shown as "&lt;{s.minGroupSize}" or —) so no one can be singled out.</p>

      <div className="grid4">
        <Stat label="Members enrolled" value={s.membersEnrolled} />
        <Stat label="Active in last 30 days" value={s.activeMembers30d} hint={s.participationRate30dPct != null ? `${s.participationRate30dPct}% participation` : null} />
        <Stat label="Sessions completed" value={s.sessionsCompleted} hint={`${s.sessionsBooked} booked`} />
        <Stat label="Positive screen, last 30 days" value={s.positiveScreenPct30d != null ? `${s.positiveScreenPct30d}%` : null} hint="Share of people whose latest check-in suggested extra support could help" />
      </div>

      <div className="card">
        <Chart title="Average wellbeing index by week (0-100)" yMax={100}
               points={s.weeklyWellbeing.map((w) => ({ label: w.week.slice(5), value: w.avgWellbeing }))} />
      </div>

      <div className="grid2">
        <div className="card">
          <h2>What's on people's minds</h2>
          {s.topThemes.length === 0 ? <p className="muted">Not enough people yet to show themes.</p> : (
            <table className="table"><tbody>{s.topThemes.map((t) => <tr key={t.theme}><td>{t.theme}</td><td>{t.people} people</td></tr>)}</tbody></table>
          )}
        </div>
        <div className="card">
          <h2>Wellness allowance this year</h2>
          <Stat label="Spent" value={inr(s.allowanceSpentInrThisYear)} hint={`of ${inr(s.allowanceBudgetInrThisYear)} budget`} />
          {s.allowanceUtilizationPct != null && (
            <div className="meter" role="meter" aria-valuenow={s.allowanceUtilizationPct} aria-valuemin="0" aria-valuemax="100">
              <div style={{ width: `${Math.min(100, s.allowanceUtilizationPct)}%` }} />
            </div>
          )}
          <p className="small muted">{s.allowanceUtilizationPct ?? 0}% used · {o.sessionsPerMemberPerYear} sessions per person at {inr(o.coveredAmountPerSessionInr)} each</p>
        </div>
      </div>
    </div>
  )
}

function Settings({ o, onSaved }) {
  const [f, setF] = useState({ sessionsPerMemberPerYear: o.sessionsPerMemberPerYear, coveredAmountPerSessionInr: o.coveredAmountPerSessionInr, emailDomain: o.emailDomain })
  const save = async () => { await api('/org/settings', { method: 'PATCH', body: f }); onSaved() }
  return (
    <div className="card row wrap">
      <label className="field"><span>Sessions per person per year</span><input type="number" min={0} max={52} value={f.sessionsPerMemberPerYear} onChange={(e) => setF({ ...f, sessionsPerMemberPerYear: Number(e.target.value) })} /></label>
      <label className="field"><span>Covered amount per session (INR)</span><input type="number" min={0} value={f.coveredAmountPerSessionInr} onChange={(e) => setF({ ...f, coveredAmountPerSessionInr: Number(e.target.value) })} /></label>
      <label className="field"><span>Email domain</span><input value={f.emailDomain} onChange={(e) => setF({ ...f, emailDomain: e.target.value })} /></label>
      <button className="btn" onClick={save}>Save</button>
    </div>
  )
}
