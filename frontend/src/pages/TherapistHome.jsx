import { useState } from 'react'
import { api, fmtDate } from '../api.js'
import { useData } from '../useData.js'

export default function TherapistHome() {
  const { data: me, reload: reloadMe } = useData('/therapist/me')
  const { data: sessions, reload } = useData('/consultations')
  const [history, setHistory] = useState(null)

  const setStatus = async (id, status) => {
    try { await api(`/consultations/${id}/status`, { method: 'PATCH', body: { status } }); reload(); reloadMe() } catch (e) { alert(e.message) }
  }
  const openHistory = async (patient) => {
    try { setHistory({ patient, ...(await api(`/therapist/patients/${patient.id}/history`)) }) } catch (e) { alert(e.message) }
  }

  if (!me) return <p className="muted center">Loading...</p>
  return (
    <div className="page">
      <h1>My practice</h1>
      {!me.verified && <p className="notice">Your profile is waiting for verification of registration number {me.licenseNumber}. Members can't see you yet.</p>}
      <div className="card">
        <h2>Sessions</h2>
        {sessions?.length === 0 && <p className="muted">No bookings yet.</p>}
        {sessions?.map((c) => (
          <div key={c.id} className="session-row">
            <div>
              <strong>{c.patient.name}</strong> · {fmtDate(c.startsAt)} · <span className={`badge s-${c.status}`}>{c.status.toLowerCase()}</span>
              {c.fromRecommendation && <span className="badge">via recommendation</span>}
              {c.reason && <p className="small">"{c.reason}"</p>}
              <Notes c={c} onSaved={reload} />
            </div>
            <div className="col">
              {c.status === 'REQUESTED' && <button className="btn small" onClick={() => setStatus(c.id, 'CONFIRMED')}>Confirm</button>}
              {c.status === 'CONFIRMED' && c.meetingUrl && <a className="btn small" href={c.meetingUrl} target="_blank" rel="noreferrer">Join video</a>}
              {c.status === 'CONFIRMED' && <button className="btn small ghost" onClick={() => setStatus(c.id, 'COMPLETED')}>Mark completed</button>}
              {c.status === 'CONFIRMED' && <button className="btn small ghost" onClick={() => setStatus(c.id, 'NO_SHOW')}>No-show</button>}
              {['REQUESTED', 'CONFIRMED'].includes(c.status) && <button className="btn small ghost" onClick={() => setStatus(c.id, 'CANCELLED')}>Cancel</button>}
              {c.shareHistory && <button className="btn small ghost" onClick={() => openHistory(c.patient)}>View shared history</button>}
            </div>
          </div>
        ))}
      </div>
      <Slots me={me} onChange={reloadMe} />
      {history && <HistoryDialog h={history} onClose={() => setHistory(null)} />}
    </div>
  )
}

function Notes({ c, onSaved }) {
  const [text, setText] = useState('')
  const [open, setOpen] = useState(false)
  const save = async () => { await api(`/consultations/${c.id}/notes`, { method: 'POST', body: { content: text } }); setText(''); onSaved() }
  return (
    <details open={open} onToggle={(e) => setOpen(e.target.open)}>
      <summary className="small">Session notes ({c.notes.length})</summary>
      {c.notes.map((n) => <p key={n.createdAt} className="note">{n.content}</p>)}
      <textarea rows={3} value={text} onChange={(e) => setText(e.target.value)} placeholder="Add a note. The member can read notes in their session list." />
      <button className="btn small" disabled={!text.trim()} onClick={save}>Save note</button>
    </details>
  )
}

function Slots({ me, onChange }) {
  const [when, setWhen] = useState('')
  const add = async () => {
    try { await api('/therapist/slots', { method: 'POST', body: { startsAt: [new Date(when).toISOString()], durationMinutes: 50 } }); setWhen(''); onChange() } catch (e) { alert(e.message) }
  }
  const remove = async (id) => { try { await api(`/therapist/slots/${id}`, { method: 'DELETE' }); onChange() } catch (e) { alert(e.message) } }
  return (
    <div className="card">
      <h2>Open times</h2>
      <div className="row">
        <input type="datetime-local" value={when} onChange={(e) => setWhen(e.target.value)} />
        <button className="btn small" disabled={!when} onClick={add}>Add time</button>
      </div>
      <div className="slots">
        {me.slots.map((s) => <button key={s.id} className="slot" title="Remove" onClick={() => remove(s.id)}>{fmtDate(s.startsAt)} ✕</button>)}
      </div>
    </div>
  )
}

function HistoryDialog({ h, onClose }) {
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal wide" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
        <h2>{h.patient.name}: shared history</h2>
        <p className="muted small">Shared by the member for their booking with you. This view has been logged.</p>
        <h3>Health records</h3>
        {h.records.length === 0 ? <p className="muted">None.</p> : <ul>{h.records.map((r) => <li key={r.id}><strong>{r.kind}</strong>: {r.title}{r.details && ` (${r.details})`}</li>)}</ul>}
        <h3>Recent check-ins</h3>
        <table className="table small">
          <thead><tr><th>When</th><th>Mood</th><th>PHQ-2</th><th>GAD-2</th><th>Risk</th><th>In their words</th></tr></thead>
          <tbody>{h.checkIns.map((c) => <tr key={c.id}><td>{fmtDate(c.createdAt)}</td><td>{c.mood}</td><td>{c.phqTotal}</td><td>{c.gadTotal}</td><td>{c.riskTier}</td><td>{c.feelingsText}</td></tr>)}</tbody>
        </table>
        <button className="btn" onClick={onClose}>Close</button>
      </div>
    </div>
  )
}
