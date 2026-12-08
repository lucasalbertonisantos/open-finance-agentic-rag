import { vi } from 'vitest'

/** A request seen by the fake API. */
export interface SeenRequest {
  method: string
  path: string
  body: unknown
  authorization: string | null
  credentials: RequestCredentials | undefined
}

type Reply = { status: number; body?: unknown } | ((request: SeenRequest) => { status: number; body?: unknown })

/**
 * Replaces fetch with a fake backend. Each route, written as "POST /api/auth/login", has a list
 * of replies used in order; the last one repeats. Unknown routes answer 404.
 */
export function fakeApi(routes: Record<string, Reply | Reply[]>) {
  const requests: SeenRequest[] = []
  const used: Record<string, number> = {}
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const headers = new Headers(init?.headers)
    const request: SeenRequest = {
      method: init?.method ?? 'GET',
      path: String(input),
      body: init?.body ? JSON.parse(String(init.body)) : undefined,
      authorization: headers.get('Authorization'),
      credentials: init?.credentials,
    }
    requests.push(request)
    const key = `${request.method} ${request.path}`
    const replies = routes[key]
    if (replies === undefined) {
      return json(404, { error: 'NOT_FOUND' })
    }
    const list = Array.isArray(replies) ? replies : [replies]
    const index = Math.min(used[key] ?? 0, list.length - 1)
    used[key] = (used[key] ?? 0) + 1
    const reply = list[index]
    const { status, body } = typeof reply === 'function' ? reply(request) : reply
    return json(status, body)
  })
  vi.stubGlobal('fetch', fetchMock)
  return {
    requests,
    /** Requests sent to a route, written as "POST /api/auth/login". */
    calls: (key: string) => requests.filter((request) => `${request.method} ${request.path}` === key),
  }
}

function json(status: number, body: unknown): Response {
  return new Response(status === 204 || body === undefined ? null : JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

/** Tokens as the backend sends them to the site: the refresh token goes in a cookie, not here. */
export const tokens = (id: number, expiresIn = 900) => ({
  accessToken: `access-${id}`,
  tokenType: 'Bearer',
  expiresIn,
})

export const user = {
  email: 'ana@example.com',
  name: 'Ana',
  birthDate: '1990-05-20',
  role: 'USER' as const,
  registeredAt: '2026-12-01T10:00:00Z',
}

export const admin = { ...user, email: 'admin@example.com', name: 'Admin', role: 'ADMIN' as const }

export const usage = {
  periodStart: '2026-12-01',
  renewsOn: '2027-01-01',
  queries: 3,
  queryLimit: 30,
  otherCalls: 10,
  otherLimit: 100,
}
