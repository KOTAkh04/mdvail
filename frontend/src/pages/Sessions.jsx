import { api, fmtDate } from '../api.js'
import { useData } from '../useData.js'
import { Link } from 'react-router-dom'

const STATUS = { REQUESTED: 'Waiting for therapist to confirm', CONFIRMED: 'Confirmed', COMPLETED: 'Completed', CANCELLED: 'Cancelled', NO_SHOW: 'Missed' }

export default function Sessions() {
  const { data, error, reload } = useData('/consultations')
  const cancel = async (id) => {
    if (!window.confirm('Cancel this session?')) return
    try { await api(`/consultations/${id}/status`, { method: 'PATCH', body: { status: 'CANCELLED' } }); reload() } catch (e) { alert(e.message) }
  }
  if (error) return <p className="error">{error.message}</p>
  if (!data) return <p className="muted center">Loading...</p>
  return (
    <div className="page">
      <h1>My sessions</h1>
      {data.length === 0 && <p>No sessions yet. <Link to="/therapists">Find a therapist</Link></p>}
      {data.map((c) => (
        <div key={c.id} className="card session">
          <div>
            <h3>{c.therapist.name}</h3>
            <p>{fmtDate(c.startsAt)} · {c.durationMinutes} min</p>
            <p className={`badge s-${c.status}`}>{STATUS[c.status]}</p>
            {c.coveredByEmployer && <p className="muted small">Covered by your organization</p>}
            {c.notes.length > 0 && (
              <details><summary>Notes from your therapist ({c.notes.length})</summary>
                {c.notes.map((n) => <p key={n.createdAt} className="note">{n.content}</p>)}
              </details>
            )}
          </div>
          <div className="col">
            {c.meetingUrl && <a className="btn" href={c.meetingUrl} target="_blank" rel="noreferrer">Join video</a>}
            {['REQUESTED', 'CONFIRMED'].includes(c.status) && <button className="btn ghost" onClick={() => cancel(c.id)}>Cancel</button>}
          </div>
        </div>
      ))}
    </div>
  )
}
