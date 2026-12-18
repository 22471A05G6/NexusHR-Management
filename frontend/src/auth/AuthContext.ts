import { createContext } from 'react'
import type { AuthSession } from '../lib/session'

export interface AuthContextValue {
  session: AuthSession | null
  permissions: string[]
  login: (email: string, password: string) => Promise<void>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)
