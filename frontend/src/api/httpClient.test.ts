import { describe, expect, it, vi } from 'vitest'
import { startSession } from '../auth/session'
import { fakeApi, tokens } from '../test/fakeApi'
import { ApiError, NETWORK_ERROR, SESSION_EXPIRED, apiRequest } from './httpClient'

describe('apiRequest', () => {
  it('sends the access token and the JSON body', async () => {
    const api = fakeApi({ 'POST /api/questions': { status: 200, body: { answer: 'ok' } } })
    startSession(tokens(1))

    const result = await apiRequest<{ answer: string }>('/api/questions', { method: 'POST', body: { question: 'q' } })

    expect(result).toEqual({ answer: 'ok' })
    expect(api.requests[0]).toMatchObject({ authorization: 'Bearer access-1', body: { question: 'q' } })
  })

  it('does not send a token to public endpoints', async () => {
    const api = fakeApi({ 'POST /api/auth/login': { status: 200, body: tokens(1) } })

    await apiRequest('/api/auth/login', { method: 'POST', body: {}, auth: false })

    expect(api.requests[0].authorization).toBeNull()
  })

  it('renews the token and repeats the request after a 401', async () => {
    const api = fakeApi({
      'GET /api/users/me': [{ status: 401 }, { status: 200, body: { name: 'Ana' } }],
      'POST /api/auth/refresh': { status: 200, body: tokens(2) },
    })
    startSession(tokens(1))

    const result = await apiRequest<{ name: string }>('/api/users/me')

    expect(result).toEqual({ name: 'Ana' })
    expect(api.calls('GET /api/users/me').map((request) => request.authorization)).toEqual([
      'Bearer access-1',
      'Bearer access-2',
    ])
  })

  it('reports an expired session when there is no token or the renewal fails', async () => {
    fakeApi({ 'GET /api/users/me': { status: 401 }, 'POST /api/auth/refresh': { status: 401 } })

    await expect(apiRequest('/api/users/me')).rejects.toMatchObject({ code: SESSION_EXPIRED })

    startSession(tokens(1))
    await expect(apiRequest('/api/users/me')).rejects.toMatchObject({ code: SESSION_EXPIRED })
  })

  it('turns the error body of the backend into an ApiError', async () => {
    fakeApi({
      'POST /api/questions': { status: 429, body: { error: 'USAGE_LIMIT_EXCEEDED', message: 'Monthly limit' } },
    })
    startSession(tokens(1))

    const error = await apiRequest('/api/questions', { method: 'POST', body: {} }).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 429, code: 'USAGE_LIMIT_EXCEEDED', message: 'Monthly limit' })
  })

  it('names the status when the error has no JSON body', async () => {
    fakeApi({ 'GET /api/users/me': { status: 502 } })
    startSession(tokens(1))

    await expect(apiRequest('/api/users/me')).rejects.toMatchObject({ status: 502, code: 'HTTP_502' })
  })

  it('returns nothing for 204 and reports a network failure', async () => {
    fakeApi({ 'POST /api/auth/logout': { status: 204 } })
    expect(await apiRequest('/api/auth/logout', { method: 'POST', body: {}, auth: false })).toBeUndefined()

    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    await expect(apiRequest('/api/users', { auth: false })).rejects.toMatchObject({ code: NETWORK_ERROR })
  })
})
