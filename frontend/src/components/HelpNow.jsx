import { useEffect } from 'react'
import { useData } from '../useData.js'
import { useAuth } from '../auth.jsx'

export function HelplineList({ lines }) {
  return (
    <ul className="helplines">
      {lines.map((h) => (
        <li key={h.phone}>
          <span>{h.name}</span>
          <a className="phone" href={`tel:${h.phone.replace(/\s/g, '')}`}>{h.phone}</a>
          {h.alt && <a className="phone alt" href={`tel:${h.alt.replace(/[^\d]/g, '')}`}>{h.alt}</a>}
        </li>
      ))}
    </ul>
  )
}

export default function HelpNow({ onClose }) {
  const { user } = useAuth()
  const { data } = useData(`/public/helplines?country=${user?.country || 'IN'}`)
  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" role="dialog" aria-modal="true" aria-labelledby="help-title" onClick={(e) => e.stopPropagation()}>
        <h2 id="help-title">You don't have to face this alone</h2>
        <p>If you might hurt yourself or someone else, or you're in danger, please contact one of these now. They're free and confidential.</p>
        {data ? <HelplineList lines={data} /> : <p className="muted">Loading...</p>}
        <p className="muted small">If you can, tell someone you trust who is near you. If you're outside India, call your local emergency number or visit findahelpline.com.</p>
        <button className="btn" onClick={onClose}>Close</button>
      </div>
    </div>
  )
}
