import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api.js'
import { homeFor, useAuth } from '../auth.jsx'
import Consent, { emptyConsent } from '../components/Consent.jsx'

function useSubmit(path) {
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const submit = async (body) => {
    setBusy(true); setError('')
    try {
      const res = await api(path, { method: 'POST', body })
      signIn(res)
      navigate(homeFor(res.user.role))
    } catch (e) { setError(e.message) } finally { setBusy(false) }
  }
  return { submit, error, busy }
}

const Field = ({ label, ...props }) => (
  <label className="field"><span>{label}</span><input {...props} /></label>
)

export function Login() {
  const [f, setF] = useState({ email: '', password: '' })
  const { submit, error, busy } = useSubmit('/auth/login')
  return (
    <form className="card narrow" onSubmit={(e) => { e.preventDefault(); submit(f) }}>
      <h1>Log in</h1>
      <Field label="Email" type="email" required value={f.email} onChange={(e) => setF({ ...f, email: e.target.value })} />
      <Field label="Password" type="password" required value={f.password} onChange={(e) => setF({ ...f, password: e.target.value })} />
      {error && <p className="error">{error}</p>}
      <button className="btn" disabled={busy}>Log in</button>
      <p className="muted small">New here? <Link to="/join">Join with your organization code</Link></p>
    </form>
  )
}

export function Join() {
  const [f, setF] = useState({ displayName: '', email: '', password: '', joinCode: '', preferredLanguage: 'English' })
  const [consent, setConsent] = useState(emptyConsent)
  const { submit, error, busy } = useSubmit('/auth/register/employee')
  const on = (k) => (e) => setF({ ...f, [k]: e.target.value })
  return (
    <form className="card narrow" onSubmit={(e) => { e.preventDefault(); submit({ ...f, consent }) }}>
      <h1>Join MindEase</h1>
      <p className="muted">Your organization gave you a code. Your employer will never see your check-ins or sessions.</p>
      <Field label="Organization code" required value={f.joinCode} onChange={on('joinCode')} placeholder="e.g. DEMO2026" />
      <Field label="Your name (or a nickname)" required value={f.displayName} onChange={on('displayName')} />
      <Field label="Work or college email" type="email" required value={f.email} onChange={on('email')} />
      <Field label="Password (8+ characters)" type="password" minLength={8} required value={f.password} onChange={on('password')} />
      <label className="field"><span>Preferred language for sessions</span>
        <select value={f.preferredLanguage} onChange={on('preferredLanguage')}>
          {['English', 'Hindi', 'Telugu', 'Tamil', 'Kannada', 'Marathi', 'Bengali'].map((l) => <option key={l}>{l}</option>)}
        </select>
      </label>
      <Consent value={consent} onChange={setConsent} />
      {error && <p className="error">{error}</p>}
      <button className="btn" disabled={busy || !consent.acceptTerms || !consent.confirmAdult || !consent.consentHealthData}>Create account</button>
    </form>
  )
}

export function OrgSignup() {
  const [f, setF] = useState({ displayName: '', email: '', password: '', organizationName: '', emailDomain: '', sessionsPerMemberPerYear: 6, coveredAmountPerSessionInr: 1000 })
  const [consent, setConsent] = useState(emptyConsent)
  const { submit, error, busy } = useSubmit('/auth/register/organization')
  const on = (k) => (e) => setF({ ...f, [k]: e.target.type === 'number' ? Number(e.target.value) : e.target.value })
  return (
    <form className="card narrow" onSubmit={(e) => { e.preventDefault(); submit({ ...f, consent }) }}>
      <h1>Bring MindEase to your organization</h1>
      <p className="muted">You'll get a join code for your people and an anonymous wellbeing dashboard. Individual data is never shown to you.</p>
      <Field label="Organization name" required value={f.organizationName} onChange={on('organizationName')} />
      <Field label="Only allow emails on this domain (optional)" value={f.emailDomain} onChange={on('emailDomain')} placeholder="acme.com" />
      <div className="row">
        <Field label="Covered sessions per person per year" type="number" min={0} max={52} value={f.sessionsPerMemberPerYear} onChange={on('sessionsPerMemberPerYear')} />
        <Field label="Covered amount per session (INR)" type="number" min={0} value={f.coveredAmountPerSessionInr} onChange={on('coveredAmountPerSessionInr')} />
      </div>
      <Field label="Your name" required value={f.displayName} onChange={on('displayName')} />
      <Field label="Your work email" type="email" required value={f.email} onChange={on('email')} />
      <Field label="Password (8+ characters)" type="password" minLength={8} required value={f.password} onChange={on('password')} />
      <Consent value={consent} onChange={setConsent} health={false} />
      <p className="small muted">By registering an organization you also agree that participation is voluntary and MindEase data is never used for employment decisions (Terms, section 4).</p>
      {error && <p className="error">{error}</p>}
      <button className="btn" disabled={busy || !consent.acceptTerms || !consent.confirmAdult}>Create organization</button>
    </form>
  )
}

export function TherapistSignup() {
  const [f, setF] = useState({ displayName: '', email: '', password: '', specialties: '', languages: 'English', bio: '', licenseNumber: '', feeInr: 1000 })
  const [consent, setConsent] = useState(emptyConsent)
  const { submit, error, busy } = useSubmit('/auth/register/therapist')
  const on = (k) => (e) => setF({ ...f, [k]: e.target.type === 'number' ? Number(e.target.value) : e.target.value })
  return (
    <form className="card narrow" onSubmit={(e) => { e.preventDefault(); submit({ ...f, consent }) }}>
      <h1>Apply as a therapist</h1>
      <p className="muted">We verify your registration (e.g. RCI or NMC) before your profile is shown to members.</p>
      <Field label="Full name" required value={f.displayName} onChange={on('displayName')} />
      <Field label="Email" type="email" required value={f.email} onChange={on('email')} />
      <Field label="Password (8+ characters)" type="password" minLength={8} required value={f.password} onChange={on('password')} />
      <Field label="Registration / license number" required value={f.licenseNumber} onChange={on('licenseNumber')} />
      <Field label="Specialties (comma separated)" required value={f.specialties} onChange={on('specialties')} placeholder="anxiety, depression, burnout, relationships, grief, trauma, sleep, academics" />
      <Field label="Languages (comma separated)" value={f.languages} onChange={on('languages')} />
      <Field label="Fee per session (INR)" type="number" min={0} value={f.feeInr} onChange={on('feeInr')} />
      <label className="field"><span>Short bio</span><textarea rows={3} maxLength={2000} value={f.bio} onChange={on('bio')} /></label>
      <Consent value={consent} onChange={setConsent} health={false} />
      {error && <p className="error">{error}</p>}
      <button className="btn" disabled={busy || !consent.acceptTerms || !consent.confirmAdult}>Apply</button>
    </form>
  )
}
