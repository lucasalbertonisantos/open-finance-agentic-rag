import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authApi, usersApi } from '../api/endpoints'
import type { UserProfile } from '../api/types'
import { AuthContext, type AuthStatus } from './authContext'
import { clearSession, getValidAccessToken, maySessionExist, onSessionEnd, startSession } from './session'

/**
 * Keeps the logged-in user for the whole interface. On start, a session left by an earlier visit
 * is restored with the refresh cookie; when the session ends by itself the user becomes anonymous
 * and the protected pages send them to the login.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<AuthStatus>(() => (maySessionExist() ? 'loading' : 'anonymous'))
  const [user, setUser] = useState<UserProfile | null>(null)
  const [sessionExpired, setSessionExpired] = useState(false)

  useEffect(() => {
    if (!maySessionExist()) {
      return
    }
    let active = true
    // A valid access token is used as is; otherwise the refresh cookie renews it
    getValidAccessToken()
      .then((token) => (token === null ? null : usersApi.profile()))
      .then((profile) => {
        if (active) {
          setUser(profile)
          setStatus(profile === null ? 'anonymous' : 'authenticated')
        }
      })
      .catch(() => {
        if (active) {
          setStatus('anonymous')
        }
      })
    return () => {
      active = false
    }
  }, [])

  useEffect(
    () =>
      onSessionEnd(() => {
        setUser(null)
        setStatus('anonymous')
        setSessionExpired(true)
      }),
    [],
  )

  const login = useCallback(async (email: string, password: string) => {
    startSession(await authApi.login(email, password))
    try {
      setUser(await usersApi.profile())
    } catch (error) {
      clearSession(true)
      throw error
    }
    setSessionExpired(false)
    setStatus('authenticated')
  }, [])

  const logout = useCallback(async () => {
    setSessionExpired(false)
    setUser(null)
    setStatus('anonymous')
    clearSession(true)
    // The browser sends the refresh cookie; the backend revokes it and removes the cookie. The
    // session ends here anyway, so a failed call only leaves the token to expire.
    await authApi.logout().catch(() => undefined)
  }, [])

  const value = useMemo(
    () => ({ status, user, isAdmin: user?.role === 'ADMIN', sessionExpired, login, logout }),
    [status, user, sessionExpired, login, logout],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
