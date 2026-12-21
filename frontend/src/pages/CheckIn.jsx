import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, fmtDate } from '../api.js'
import { HelplineList } from '../components/HelpNow.jsx'

export const RECOMMENDATION_TEXT = {
  SELF_CARE: { title: 'A few things that may help', tone: 'calm' },
  SUGGEST_THERAPY: { title: 'Talking to someone could help', tone: 'gentle' },
  RECOMMEND_THERAPY: { title: 'We recommend a session with a therapist', tone: 'firm' },
  URGENT_HELP: { title: 'Please reach out for support now', tone: 'urgent' },
}

const OPTIONS = ['Not at all', 'Several days', 'More than half the days', 'Nearly every day']
const QUESTIONS = [
  ['phq1', 'Little interest or pleasure in doing things'],
  ['phq2', 'Feeling down, depressed, or hopeless'],
  ['gad1', 'Feeling nervous, anxious, or on edge'],
  ['gad2', 'Not being able to stop or control worrying'],
]

export default function CheckIn() {
  const [f, setF] = useState({ mood: 5, phq1: null, phq2: null, gad1: null, gad2: null, feelingsText: '' })
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const complete = QUESTIONS.every(([k]) => f[k] !== null)

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true); setError('')
    try { setResult(await api('/check-ins', { method: 'POST', body: f })) } catch (err) { setError(err.message) } finally { setBusy(false) }
  }

  if (result) return <Result r={result} onAgain={() => { setResult(null); setF({ ...f, feelingsText: '' }) }} />

  return (
    <form className="page narrow-page" onSubmit={submit}>
      <h1>How are you, really?</h1>
      <div className="card">
        <label className="field">
          <span>Overall mood right now: <strong>{f.mood}/10</strong></span>
          <input type="range" min="1" max="10" value={f.mood} onChange={(e) => setF({ ...f, mood: Number(e.target.value) })} />
          <span className="range-labels"><span>Very low</span><span>Great</span></span>
        </label>
      </div>
      <div className="card">
        <p><strong>Over the last 2 weeks, how often have you been bothered by:</strong></p>
        {QUESTIONS.map(([k, q]) => (
          <fieldset key={k} className="likert">
            <legend>{q}</legend>
            {OPTIONS.map((o, i) => (
              <label key={o} className={f[k] === i ? 'on' : ''}>
                <input type="radio" name={k} checked={f[k] === i} onChange={() => setF({ ...f, [k]: i })} /> {o}
              </label>
            ))}
          </fieldset>
        ))}
        <p className="muted small">These are the PHQ-2 and GAD-2 screening questions. They help spot when extra support may help; they are not a diagnosis.</p>
      </div>
      <div className="card">
        <label className="field">
          <span>In your own words, what's on your mind? (optional)</span>
          <textarea rows={5} maxLength={4000} value={f.feelingsText} onChange={(e) => setF({ ...f, feelingsText: e.target.value })}
                    placeholder="Work, sleep, family, anything. Only you, and a therapist you choose to share with, can read this." />
        </label>
      </div>
      {error && <p className="error">{error}</p>}
      <button className="btn" disabled={busy || !complete}>{busy ? 'Thinking...' : 'Get my recommendation'}</button>
    </form>
  )
}

function Result({ r, onAgain }) {
  const t = RECOMMENDATION_TEXT[r.recommendation]
  return (
    <div className="page narrow-page">
      {r.helplines?.length > 0 && (
        <div className={`card urgent ${r.recommendation === 'URGENT_HELP' ? '' : 'soft'}`}>
          <h2>{r.recommendation === 'URGENT_HELP' ? 'Please contact someone now' : 'Support is available any time'}</h2>
          <HelplineList lines={r.helplines} />
        </div>
      )}
      <div className={`card rec rec-${r.recommendation}`}>
        <h1>{t.title}</h1>
        <p>{r.summary}</p>
        <h3>Small steps for today</h3>
        <ul>{r.selfCareSteps.map((s) => <li key={s}>{s}</li>)}</ul>
        <p className="muted small">Wellbeing index {r.wellbeingIndex}/100 {r.emotions.length > 0 && `· ${r.emotions.join(', ')}`}</p>
        <details className="small">
          <summary>Why this recommendation?</summary>
          <ul>{r.reasoning.map((x) => <li key={x}>{x}</li>)}</ul>
          <p className="muted">Automated suggestions can be wrong and are not medical advice.</p>
        </details>
      </div>

      {r.matches.length > 0 && (
        <div className="card">
          <h2>{r.recommendation === 'SELF_CARE' ? 'If you ever want to talk to someone' : 'Therapists who fit what you shared'}</h2>
          <div className="matches">
            {r.matches.map((m) => (
              <div key={m.id} className="match">
                <strong>{m.name}</strong>
                <span className="muted small">{m.specialties.join(', ')} · {m.languages.join(', ')}</span>
                {m.matchReasons.length > 0 && <span className="small">{m.matchReasons.join(' · ')}</span>}
                <span className="small">Next available: {fmtDate(m.nextSlot)}</span>
                <Link className="btn small" to={`/therapists?therapist=${m.id}&checkIn=${r.id}`}>Book</Link>
              </div>
            ))}
          </div>
        </div>
      )}
      <button className="btn ghost" onClick={onAgain}>Done</button>
    </div>
  )
}
