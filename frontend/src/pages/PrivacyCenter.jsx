import { useNavigate } from 'react-router-dom'
import { api, fmtDate } from '../api.js'
import { useAuth } from '../auth.jsx'
import { useData } from '../useData.js'

export default function PrivacyCenter() {
  const { user, setUser, signOut } = useAuth()
  const { data: log } = useData(user.role === 'EMPLOYEE' ? '/me/access-log' : null)
  const navigate = useNavigate()

  const download = async () => {
    const data = await api('/me/export')
    const url = URL.createObjectURL(new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }))
    const a = Object.assign(document.createElement('a'), { href: url, download: 'mindease-my-data.json' })
    a.click()
    URL.revokeObjectURL(url)
  }
  const toggleConsent = async () => setUser(await api('/me/consent', { method: 'POST', body: { healthData: !user.healthDataConsent } }))
  const deleteAccount = async () => {
    if (window.prompt('This permanently deletes your account, check-ins, records and sessions. Type DELETE to confirm.') !== 'DELETE') return
    try { await api('/me', { method: 'DELETE' }); signOut(); navigate('/') } catch (e) { alert(e.message) }
  }

  return (
    <div className="page narrow-page">
      <h1>Privacy center</h1>
      <div className="card">
        <h2>Who can see what</h2>
        <ul>
          <li><strong>You</strong>: everything.</li>
          <li><strong>A therapist you book</strong>: your booking reason. Your check-ins and records only if you tick "share" for that booking.</li>
          <li><strong>Your organization</strong>: only anonymous totals of 5 or more people. Never your name, answers or sessions.</li>
        </ul>
      </div>
      {user.role === 'EMPLOYEE' && (
        <div className="card">
          <h2>Consent to process wellbeing data</h2>
          <p>{user.healthDataConsent ? 'On. Your check-ins are analysed to give you suggestions.' : 'Off. Check-ins and new records are paused.'}</p>
          <button className="btn ghost" onClick={toggleConsent}>{user.healthDataConsent ? 'Withdraw consent' : 'Give consent'}</button>
        </div>
      )}
      {user.role === 'EMPLOYEE' && (
        <div className="card">
          <h2>Who opened my history</h2>
          {log?.length ? (
            <ul>{log.map((a, i) => <li key={i}>Therapist #{a.actorId} viewed your history on {fmtDate(a.at)}</li>)}</ul>
          ) : <p className="muted">No one has opened your history.</p>}
        </div>
      )}
      <div className="card">
        <h2>Your data</h2>
        <div className="row">
          <button className="btn ghost" onClick={download}>Download my data</button>
          {user.role === 'EMPLOYEE' && <button className="btn danger" onClick={deleteAccount}>Delete my account</button>}
        </div>
      </div>
    </div>
  )
}
