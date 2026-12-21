import { useState } from 'react'
import { api, fmtDate } from '../api.js'
import { useData } from '../useData.js'

const KINDS = { condition: 'Condition', medication: 'Medication', allergy: 'Allergy', therapy: 'Past therapy', other: 'Other' }

export default function Records() {
  const { data: records, reload } = useData('/me/records')
  const { data: checkIns } = useData('/check-ins')
  const [f, setF] = useState({ kind: 'condition', title: '', details: '' })
  const [error, setError] = useState('')

  const add = async (e) => {
    e.preventDefault(); setError('')
    try { await api('/me/records', { method: 'POST', body: f }); setF({ ...f, title: '', details: '' }); reload() } catch (err) { setError(err.message) }
  }
  const remove = async (id) => { await api(`/me/records/${id}`, { method: 'DELETE' }); reload() }

  return (
    <div className="page">
      <h1>My health history</h1>
      <p className="muted">Encrypted and private to you. Share it with a therapist only when you book, if you want to.</p>
      <form className="card row wrap" onSubmit={add}>
        <label className="field"><span>Type</span>
          <select value={f.kind} onChange={(e) => setF({ ...f, kind: e.target.value })}>
            {Object.entries(KINDS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </label>
        <label className="field grow"><span>What</span><input required maxLength={200} value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} placeholder="e.g. Migraine, Vitamin D, CBT in 2024" /></label>
        <label className="field grow"><span>Details (optional)</span><input maxLength={4000} value={f.details} onChange={(e) => setF({ ...f, details: e.target.value })} /></label>
        <button className="btn">Add</button>
        {error && <p className="error">{error}</p>}
      </form>
      <div className="card">
        {records?.length === 0 && <p className="muted">Nothing added yet.</p>}
        <table className="table">
          <tbody>
            {records?.map((r) => (
              <tr key={r.id}>
                <td><span className="badge">{KINDS[r.kind]}</span></td>
                <td><strong>{r.title}</strong>{r.details && <div className="muted small">{r.details}</div>}</td>
                <td className="small muted">{fmtDate(r.createdAt)}</td>
                <td><button className="linklike" onClick={() => remove(r.id)}>Remove</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="card">
        <h2>Check-in history</h2>
        <table className="table small">
          <thead><tr><th>When</th><th>Mood</th><th>PHQ-2</th><th>GAD-2</th><th>Wellbeing</th><th>Recommendation</th></tr></thead>
          <tbody>
            {checkIns?.map((c) => (
              <tr key={c.id}><td>{fmtDate(c.createdAt)}</td><td>{c.mood}</td><td>{c.phqTotal}</td><td>{c.gadTotal}</td><td>{c.wellbeingIndex}</td><td>{c.recommendation.replace('_', ' ').toLowerCase()}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
