import { createContext } from 'react'
import type { UserProfile } from '../api/types'

export type AuthStatus = 'loading' | 'authenticated' | 'anonymous'

export interface AuthContextValue {
  status: AuthStatus
  user: UserProfile | null
  isAdmin: boolean
  /** Whether the last session ended on its own (expired or revoked), not by logout. */
  sessionExpired: boolean
  login: (email: string, password: string) => Promise<void>
  logout: () => Promise<void>
}

/** The logged-in user, given by AuthProvider and read with useAuth. */
export const AuthContext = createContext<AuthContextValue | null>(null)
