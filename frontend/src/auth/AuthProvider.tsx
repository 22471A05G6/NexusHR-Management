import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, jsonBody } from '../lib/api'
import { getPermissions, getSession, saveSession, type AuthSession } from '../lib/session'
import { AuthContext } from './AuthContext'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(() => getSession())

  useEffect(() => {
    const expire = () => {
      saveSession(null)
      setSession(null)
    }
    window.addEventListener('auth:expired', expire)
    return () => window.removeEventListener('auth:expired', expire)
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    const tokens = await api<AuthSession>('/api/auth/login', {
      method: 'POST',
      body: jsonBody({ userEmail: email, password }),
    })
    saveSession(tokens)
    setSession(tokens)
  }, [])

  const logout = useCallback(async () => {
    const current = session
    saveSession(null)
    setSession(null)
    if (current) {
      await api<void>('/api/auth/logout', {
        method: 'POST',
        body: jsonBody({ refreshToken: current.refreshToken }),
      })
    }
  }, [session])

  const value = useMemo(
    () => ({
      session,
      permissions: session ? getPermissions(session.token) : [],
      login,
      logout,
    }),
    [login, logout, session],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
