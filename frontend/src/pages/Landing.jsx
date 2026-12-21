import { Link } from 'react-router-dom'
import { useData } from '../useData.js'

export default function Landing() {
  const { data: s } = useData('/public/stats')
  return (
    <div className="landing">
      <section className="hero">
        <h1>Private wellbeing support your people will actually use.</h1>
        <p className="lead">
          MindEase gives employees and students a two-minute check-in, an AI that reads how they really feel, and a direct path
          to a licensed therapist, paid from your wellness allowance. HR sees the trend, never the person.
        </p>
        <div className="row">
          <Link className="btn" to="/join">I have an organization code</Link>
          <Link className="btn ghost" to="/for-organizations">Bring MindEase to my organization</Link>
        </div>
      </section>

      <section className="grid3">
        <div className="card">
          <h3>1. Check in</h3>
          <p>Rate your mood, answer four standard screening questions, and say how you feel in your own words.</p>
        </div>
        <div className="card">
          <h3>2. Get a recommendation</h3>
          <p>The MindEase agent looks at your answers and recent trend, then suggests self-care, a therapist who fits, or urgent help.</p>
        </div>
        <div className="card">
          <h3>3. Talk to someone</h3>
          <p>Book an online session with a verified therapist in your language. Your employer's allowance covers it.</p>
        </div>
      </section>

      <section className="card privacy-promise">
        <h2>Our privacy promise</h2>
        <ul>
          <li>Your employer never sees your check-ins, records, sessions or name, only anonymous totals of 5 or more people.</li>
          <li>Your words are encrypted. A therapist sees your history only if you choose to share it, and you can see every access.</li>
          <li>Download or delete everything, any time.</li>
        </ul>
      </section>

      {s && (
        <section className="grid3 stats-strip">
          <div><strong>{s.organizations}</strong><span>organizations</span></div>
          <div><strong>{s.checkIns}</strong><span>check-ins</span></div>
          <div><strong>{s.sessionsCompleted}</strong><span>sessions completed</span></div>
        </section>
      )}

      <p className="center muted">Are you a licensed therapist? <Link to="/for-therapists">Apply to join</Link></p>
    </div>
  )
}
