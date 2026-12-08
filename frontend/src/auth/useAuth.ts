import { useContext } from 'react'
import { AuthContext, type AuthContextValue } from './authContext'

/** Gives the logged-in user and the login and logout actions. */
export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (context === null) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return context
}
