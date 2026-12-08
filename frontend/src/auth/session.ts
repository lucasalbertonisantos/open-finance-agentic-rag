import type { TokenResponse } from '../api/types'

/**
 * Session of the logged-in user, outside React so the HTTP client can use it.
 *
 * The access token (15 minutes) stays only in memory. The refresh token (7 days) never reaches
 * JavaScript: the backend keeps it in an HttpOnly cookie, sent by the browser only to
 * /api/auth, so a script injected in the page (XSS) cannot read it. A page reload renews the
 * access token with that cookie.
 *
 * localStorage keeps only a hint that a session may exist, not a token: without it, a visitor
 * who never logged in does not call the renewal on every page.
 *
 * The backend accepts each refresh token once, and a reused one revokes every session of the
 * user. So only one renewal runs at a time: concurrent callers share the same promise.
 */

export const SESSION_HINT_KEY = 'openfinance.session'
export const REFRESH_PATH = '/api/auth/refresh'

/** Renew this long before the access token expires, so a request does not arrive with it expired. */
const EXPIRY_MARGIN_MS = 30_000

let accessToken: string | null = null
let expiresAt = 0
let refreshing: Promise<boolean> | null = null
const listeners = new Set<() => void>()

/** Stores the access token of a login or renewal. */
export function startSession(tokens: TokenResponse): void {
  accessToken = tokens.accessToken
  expiresAt = Date.now() + tokens.expiresIn * 1000
  localStorage.setItem(SESSION_HINT_KEY, '1')
}

/**
 * Forgets the session. Unless the user asked for it (logout), the listeners are told that the
 * session ended by itself.
 */
export function clearSession(byUser = false): void {
  const hadSession = maySessionExist()
  accessToken = null
  expiresAt = 0
  localStorage.removeItem(SESSION_HINT_KEY)
  if (hadSession && !byUser) {
    listeners.forEach((listener) => listener())
  }
}

/** Whether a session may exist: a login happened in this browser and did not end since. */
export function maySessionExist(): boolean {
  return accessToken !== null || localStorage.getItem(SESSION_HINT_KEY) !== null
}

/** Calls the listener when the session ends, for example when the renewal is refused. */
export function onSessionEnd(listener: () => void): () => void {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

/** Gives an access token still valid, renewing it if needed; null when there is no session. */
export async function getValidAccessToken(): Promise<string | null> {
  if (accessToken !== null && Date.now() < expiresAt - EXPIRY_MARGIN_MS) {
    return accessToken
  }
  return (await refreshSession()) ? accessToken : null
}

/** Renews the access token with the cookie, once at a time. Resolves false when refused. */
export function refreshSession(): Promise<boolean> {
  if (refreshing === null) {
    refreshing = renew().finally(() => {
      refreshing = null
    })
  }
  return refreshing
}

async function renew(): Promise<boolean> {
  if (!maySessionExist()) {
    return false
  }
  let response: Response
  try {
    // No body: the browser sends the HttpOnly cookie, and the new one comes in Set-Cookie
    response = await fetch(REFRESH_PATH, { method: 'POST', credentials: 'same-origin' })
  } catch {
    return false
  }
  if (!response.ok) {
    // Expired, revoked or already used: the user must log in again. A server error (5xx) keeps
    // the session, so the next attempt can still work.
    if (response.status < 500) {
      clearSession()
    }
    return false
  }
  startSession((await response.json()) as TokenResponse)
  return true
}
