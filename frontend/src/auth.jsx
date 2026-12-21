import { createContext, useContext, useEffect, useState } from 'react'
import { api, getToken, setToken } from './api.js'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [ready, setReady] = useState(false)

  useEffect(() => {
    if (!getToken()) return setReady(true)
    api('/me').then(setUser).catch(() => setToken(null)).finally(() => setReady(true))
  }, [])

  const signIn = ({ token, user }) => { setToken(token); setUser(user) }
  const signOut = () => { setToken(null); setUser(null) }
  const refresh = () => api('/me').then(setUser)

  return <AuthContext.Provider value={{ user, ready, signIn, signOut, refresh, setUser }}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)

export const homeFor = (role) => ({ EMPLOYEE: '/dashboard', THERAPIST: '/therapist', ORG_ADMIN: '/org', PLATFORM_ADMIN: '/admin' })[role] || '/'
