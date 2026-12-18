export interface AuthSession {
  token: string
  refreshToken: string
  role: string
}

const SESSION_KEY = 'nexushr.session'

export function getSession(): AuthSession | null {
  const value = localStorage.getItem(SESSION_KEY)
  if (!value) return null

  try {
    const session = JSON.parse(value) as AuthSession
    if (session.token && session.refreshToken && session.role) return session
  } catch {
    // Discard malformed local session data and require a fresh sign-in.
  }
  localStorage.removeItem(SESSION_KEY)
  return null
}

export function saveSession(session: AuthSession | null) {
  if (session) localStorage.setItem(SESSION_KEY, JSON.stringify(session))
  else localStorage.removeItem(SESSION_KEY)
}

export function getPermissions(token: string): string[] {
  try {
    const payload = token.split('.')[1]
    if (!payload) return []
    const base64 = payload.replace(/-/g, '+').replace(/_/g, '/')
    const claims = JSON.parse(atob(base64)) as { permissions?: unknown }
    return Array.isArray(claims.permissions)
      ? claims.permissions.filter((permission): permission is string => typeof permission === 'string')
      : []
  } catch {
    return []
  }
}

export function notifySessionExpired() {
  window.dispatchEvent(new Event('auth:expired'))
}
