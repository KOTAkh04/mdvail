import { Link } from 'react-router-dom'
import { useAuth } from '../auth.jsx'
import { fmtDate, fmtDay } from '../api.js'
import { useData } from '../useData.js'
import Chart from '../components/Chart.jsx'
import Stat from '../components/Stat.jsx'
import { RECOMMENDATION_TEXT } from './CheckIn.jsx'

export default function Dashboard() {
  const { user } = useAuth()
  const { data: checkIns } = useData('/check-ins')
  const { data: allowance } = useData('/consultations/allowance')
  const { data: sessions } = useData('/consultations')
  const latest = checkIns?.[0]
  const upcoming = sessions?.filter((s) => ['REQUESTED', 'CONFIRMED'].includes(s.status)) || []
  const trend = (checkIns || []).slice(0, 20).reverse().map((c) => ({ label: fmtDay(c.createdAt), value: c.wellbeingIndex }))

  return (
    <div className="page">
      <h1>Hi {user.displayName}</h1>
      {!user.healthDataConsent && (
        <p className="notice">You've withdrawn consent for wellbeing data, so check-ins are paused. You can turn it back on in <Link to="/privacy-center">Privacy</Link>.</p>
      )}
      <div className="grid3">
        <Stat label="Latest wellbeing (0-100)" value={latest?.wellbeingIndex} hint={latest ? fmtDate(latest.createdAt) : 'No check-ins yet'} />
        <Stat label="Covered sessions left this year" value={allowance ? `${allowance.remaining} of ${allowance.perYear}` : null} hint={user.organization} />
        <Stat label="Upcoming sessions" value={upcoming.length} />
      </div>

      {latest ? (
        <div className={`card rec rec-${latest.recommendation}`}>
          <h2>{RECOMMENDATION_TEXT[latest.recommendation].title}</h2>
          <p>{latest.summary}</p>
          <ul>{latest.selfCareSteps.map((s) => <li key={s}>{s}</li>)}</ul>
          <div className="row">
            <Link className="btn" to="/check-in">New check-in</Link>
            {latest.recommendation !== 'SELF_CARE' && <Link className="btn ghost" to={`/therapists?checkIn=${latest.id}`}>Find a therapist</Link>}
          </div>
        </div>
      ) : (
        <div className="card">
          <h2>Start with a two-minute check-in</h2>
          <p>Tell us how you've been. You'll get suggestions right away, and a therapist match if it would help.</p>
          <Link className="btn" to="/check-in">Check in</Link>
        </div>
      )}

      {trend.length > 1 && <div className="card"><Chart title="Your wellbeing over time" points={trend} yMax={100} /></div>}
    </div>
  )
}
