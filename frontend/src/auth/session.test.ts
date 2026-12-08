import { afterEach, describe, expect, it, vi } from 'vitest'
import { fakeApi, tokens } from '../test/fakeApi'
import {
  SESSION_HINT_KEY,
  clearSession,
  getValidAccessToken,
  maySessionExist,
  onSessionEnd,
  refreshSession,
  startSession,
} from './session'

describe('session', () => {
  afterEach(() => {
    vi.useRealTimers()
  })

  it('keeps the access token in memory and only a hint of the session in localStorage', async () => {
    fakeApi({})
    startSession(tokens(1))

    expect(await getValidAccessToken()).toBe('access-1')
    expect(localStorage.getItem(SESSION_HINT_KEY)).toBe('1')
    expect(JSON.stringify({ ...localStorage })).not.toContain('access-1')
  })

  it('renews the access token with the cookie shortly before it expires', async () => {
    vi.useFakeTimers()
    const api = fakeApi({ 'POST /api/auth/refresh': { status: 200, body: tokens(2) } })
    startSession(tokens(1, 900))

    vi.advanceTimersByTime(871_000)

    expect(await getValidAccessToken()).toBe('access-2')
    const renewal = api.calls('POST /api/auth/refresh')[0]
    expect(renewal.body).toBeUndefined()
    expect(renewal.credentials).toBe('same-origin')
  })

  it('sends one renewal when many requests need it at the same time', async () => {
    const api = fakeApi({ 'POST /api/auth/refresh': { status: 200, body: tokens(2) } })
    localStorage.setItem(SESSION_HINT_KEY, '1')

    const results = await Promise.all([getValidAccessToken(), getValidAccessToken(), refreshSession()])

    expect(results).toEqual(['access-2', 'access-2', true])
    expect(api.calls('POST /api/auth/refresh')).toHaveLength(1)
  })

  it('ends the session when the renewal is refused', async () => {
    fakeApi({ 'POST /api/auth/refresh': { status: 401, body: { error: 'INVALID_TOKEN' } } })
    localStorage.setItem(SESSION_HINT_KEY, '1')
    const ended = vi.fn()
    onSessionEnd(ended)

    expect(await getValidAccessToken()).toBeNull()
    expect(maySessionExist()).toBe(false)
    expect(ended).toHaveBeenCalledOnce()
  })

  it('keeps the session when the server fails or cannot be reached, so it can try again', async () => {
    fakeApi({ 'POST /api/auth/refresh': { status: 503 } })
    localStorage.setItem(SESSION_HINT_KEY, '1')

    expect(await refreshSession()).toBe(false)
    expect(maySessionExist()).toBe(true)

    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    expect(await refreshSession()).toBe(false)
    expect(maySessionExist()).toBe(true)
  })

  it('does not call the renewal for a visitor who never logged in, and warns nobody', async () => {
    const api = fakeApi({})
    const ended = vi.fn()
    const stop = onSessionEnd(ended)

    expect(await getValidAccessToken()).toBeNull()
    clearSession()

    expect(api.requests).toHaveLength(0)
    expect(ended).not.toHaveBeenCalled()
    stop()
  })

  it('does not warn when the user logs out', () => {
    const ended = vi.fn()
    const stop = onSessionEnd(ended)
    startSession(tokens(1))

    clearSession(true)

    expect(maySessionExist()).toBe(false)
    expect(ended).not.toHaveBeenCalled()
    stop()
  })
})
