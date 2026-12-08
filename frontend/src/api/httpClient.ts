import { getValidAccessToken, refreshSession } from '../auth/session'
import type { ErrorResponse } from './types'

/** An answer of the API that is not a success, with the error code sent by the backend. */
export class ApiError extends Error {
  readonly status: number
  readonly code: string

  constructor(status: number, code: string, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export const SESSION_EXPIRED = 'SESSION_EXPIRED'
export const NETWORK_ERROR = 'NETWORK_ERROR'

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE'
  body?: unknown
  /** Whether the request needs the access token. Default true. */
  auth?: boolean
}

/**
 * Calls the API. Authenticated requests carry the access token, renewed before it expires; a
 * 401 renews it once and repeats the request.
 */
export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, auth = true } = options
  let token: string | null = null
  if (auth) {
    token = await getValidAccessToken()
    if (token === null) {
      throw sessionExpired()
    }
  }
  let response = await send(path, method, body, token)
  if (auth && response.status === 401) {
    if (!(await refreshSession())) {
      throw sessionExpired()
    }
    response = await send(path, method, body, await getValidAccessToken())
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function send(path: string, method: string, body: unknown, token: string | null): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  if (token !== null) {
    headers.Authorization = `Bearer ${token}`
  }
  try {
    return await fetch(path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, NETWORK_ERROR, 'The server could not be reached')
  }
}

async function toApiError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as ErrorResponse
    return new ApiError(response.status, body.error ?? `HTTP_${response.status}`, body.message ?? '')
  } catch {
    return new ApiError(response.status, `HTTP_${response.status}`, response.statusText)
  }
}

function sessionExpired(): ApiError {
  return new ApiError(401, SESSION_EXPIRED, 'The session expired')
}
