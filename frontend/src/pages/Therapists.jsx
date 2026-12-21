import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { api, fmtDate } from '../api.js'
import { useData } from '../useData.js'

export default function Therapists() {
  const [params] = useSearchParams()
  const checkInId = params.get('checkIn')
  const focus = params.get('therapist')
  const { data: list, error } = useData('/therapists')
  const { data: allowance } = useData('/consultations/allowance')
  const [booking, setBooking] = useState(null) // { therapist, slot }

  if (error) return <p className="error">{error.message}</p>
  if (!list) return <p className="muted center">Loading...</p>
  const sorted = focus ? [...list].sort((a, b) => (String(b.id) === focus) - (String(a.id) === focus)) : list

  return (
    <div className="page">
      <h1>Book a session</h1>
      <p className="muted">All therapists are verified. {allowance && allowance.perYear > 0 && `You have ${allowance.remaining} covered session${allowance.remaining === 1 ? '' : 's'} left this year.`}</p>
      {sorted.length === 0 && <p>No therapists are available right now. Please check back soon.</p>}
      {sorted.map((t) => (
        <div key={t.id} className={`card therapist ${String(t.id) === focus ? 'focus' : ''}`}>
          <div>
            <h2>{t.name}</h2>
            <p className="muted small">{t.specialties.join(', ')} · {t.languages.join(', ')} · ₹{t.feeInr}/session</p>
            {t.bio && <p>{t.bio}</p>}
          </div>
          <div className="slots">
            {t.slots.length === 0 && <span className="muted small">No open times</span>}
            {t.slots.map((s) => (
              <button key={s.id} className="slot" onClick={() => setBooking({ therapist: t, slot: s })}>{fmtDate(s.startsAt)}</button>
            ))}
          </div>
        </div>
      ))}
      {booking && <BookDialog {...booking} checkInId={checkInId} allowance={allowance} onClose={() => setBooking(null)} />}
    </div>
  )
}

function BookDialog({ therapist, slot, checkInId, allowance, onClose }) {
  const [reason, setReason] = useState('')
  const [shareHistory, setShareHistory] = useState(false)
  const [useAllowance, setUseAllowance] = useState(true)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const navigate = useNavigate()

  const book = async () => {
    setBusy(true); setError('')
    try {
      await api('/consultations', { method: 'POST', body: { slotId: slot.id, reason, shareHistory, useAllowance, fromCheckInId: checkInId ? Number(checkInId) : null } })
      navigate('/sessions')
    } catch (e) { setError(e.message); setBusy(false) }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
        <h2>Book {therapist.name}</h2>
        <p><strong>{fmtDate(slot.startsAt)}</strong> · {slot.durationMinutes} minutes · online video</p>
        <label className="field"><span>What would you like help with? (optional, only the therapist sees this)</span>
          <textarea rows={3} maxLength={2000} value={reason} onChange={(e) => setReason(e.target.value)} />
        </label>
        <label className="check">
          <input type="checkbox" checked={shareHistory} onChange={(e) => setShareHistory(e.target.checked)} />
          Share my check-ins and health records with this therapist. They can only view them for this booking, and every view is logged.
        </label>
        {allowance && allowance.perYear > 0 && (
          <label className="check">
            <input type="checkbox" checked={useAllowance} disabled={allowance.remaining === 0} onChange={(e) => setUseAllowance(e.target.checked)} />
            Use a covered session from my organization ({allowance.remaining} left). Cancelling less than 12 hours before uses up the credit.
          </label>
        )}
        {error && <p className="error">{error}</p>}
        <div className="row">
          <button className="btn" disabled={busy} onClick={book}>Request booking</button>
          <button className="btn ghost" onClick={onClose}>Cancel</button>
        </div>
      </div>
    </div>
  )
}
