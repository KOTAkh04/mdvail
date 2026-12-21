import { useState } from 'react'
import { Link, Navigate, NavLink, Route, Routes, useNavigate } from 'react-router-dom'
import { homeFor, useAuth } from './auth.jsx'
import HelpNow from './components/HelpNow.jsx'
import Landing from './pages/Landing.jsx'
import { Login, Join, OrgSignup, TherapistSignup } from './pages/Auth.jsx'
import Dashboard from './pages/Dashboard.jsx'
import CheckIn from './pages/CheckIn.jsx'
import Therapists from './pages/Therapists.jsx'
import Sessions from './pages/Sessions.jsx'
import Records from './pages/Records.jsx'
import PrivacyCenter from './pages/PrivacyCenter.jsx'
import TherapistHome from './pages/TherapistHome.jsx'
import OrgHome from './pages/OrgHome.jsx'
import AdminHome from './pages/AdminHome.jsx'
import Legal from './pages/Legal.jsx'

const NAV = {
  EMPLOYEE: [['/dashboard', 'Home'], ['/check-in', 'Check in'], ['/therapists', 'Therapists'], ['/sessions', 'Sessions'], ['/records', 'My records'], ['/privacy-center', 'Privacy']],
  THERAPIST: [['/therapist', 'My practice']],
  ORG_ADMIN: [['/org', 'Organization']],
  PLATFORM_ADMIN: [['/admin', 'Platform']],
}

function Protected({ roles, children }) {
  const { user, ready } = useAuth()
  if (!ready) return <p className="muted center">Loading...</p>
  if (!user) return <Navigate to="/login" replace />
  if (roles && !roles.includes(user.role)) return <Navigate to={homeFor(user.role)} replace />
  return children
}

export default function App() {
  const { user, signOut } = useAuth()
  const [help, setHelp] = useState(false)
  const navigate = useNavigate()

  return (
    <div className="app">
      <header className="topbar">
        <Link to={user ? homeFor(user.role) : '/'} className="brand">Mind<span>Ease</span></Link>
        <nav>
          {user && (NAV[user.role] || []).map(([to, label]) => <NavLink key={to} to={to}>{label}</NavLink>)}
        </nav>
        <div className="topbar-right">
          <button className="btn help" onClick={() => setHelp(true)}>Need help now?</button>
          {user ? (
            <button className="btn ghost" onClick={() => { signOut(); navigate('/') }}>Log out</button>
          ) : (
            <Link className="btn ghost" to="/login">Log in</Link>
          )}
        </div>
      </header>

      <main>
        <Routes>
          <Route path="/" element={user ? <Navigate to={homeFor(user.role)} /> : <Landing />} />
          <Route path="/login" element={<Login />} />
          <Route path="/join" element={<Join />} />
          <Route path="/for-organizations" element={<OrgSignup />} />
          <Route path="/for-therapists" element={<TherapistSignup />} />
          <Route path="/terms" element={<Legal doc="TERMS_OF_SERVICE" />} />
          <Route path="/privacy" element={<Legal doc="PRIVACY_POLICY" />} />
          <Route path="/dashboard" element={<Protected roles={['EMPLOYEE']}><Dashboard /></Protected>} />
          <Route path="/check-in" element={<Protected roles={['EMPLOYEE']}><CheckIn /></Protected>} />
          <Route path="/therapists" element={<Protected roles={['EMPLOYEE']}><Therapists /></Protected>} />
          <Route path="/sessions" element={<Protected roles={['EMPLOYEE']}><Sessions /></Protected>} />
          <Route path="/records" element={<Protected roles={['EMPLOYEE']}><Records /></Protected>} />
          <Route path="/privacy-center" element={<Protected><PrivacyCenter /></Protected>} />
          <Route path="/therapist" element={<Protected roles={['THERAPIST']}><TherapistHome /></Protected>} />
          <Route path="/org" element={<Protected roles={['ORG_ADMIN']}><OrgHome /></Protected>} />
          <Route path="/admin" element={<Protected roles={['PLATFORM_ADMIN']}><AdminHome /></Protected>} />
          <Route path="*" element={<Navigate to="/" />} />
        </Routes>
      </main>

      <footer className="footer">
        <p>
          MindEase offers self-help suggestions and access to licensed professionals. It is not a medical service and not for
          emergencies. In India, call <strong>Tele-MANAS 14416</strong> or <strong>112</strong> if you are in danger.
        </p>
        <p><Link to="/terms">Terms of Service</Link> · <Link to="/privacy">Privacy Policy</Link></p>
      </footer>

      {help && <HelpNow onClose={() => setHelp(false)} />}
    </div>
  )
}
