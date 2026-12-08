import { apiRequest } from './httpClient'
import type {
  AnswerResponse,
  MessageResponse,
  PasswordResponse,
  SignupRequest,
  TokenResponse,
  Usage,
  UserProfile,
} from './types'

// One function per backend endpoint used by the interface.

// The refresh token travels only in the HttpOnly cookie set by the login, never in the body
export const authApi = {
  login: (email: string, password: string) =>
    apiRequest<TokenResponse>('/api/auth/login', { method: 'POST', body: { email, password }, auth: false }),
  logout: () => apiRequest<void>('/api/auth/logout', { method: 'POST', auth: false }),
}

export const usersApi = {
  signup: (request: SignupRequest) =>
    apiRequest<MessageResponse>('/api/users', { method: 'POST', body: request, auth: false }),
  activate: (token: string) =>
    apiRequest<PasswordResponse>('/api/users/activation', { method: 'POST', body: { token }, auth: false }),
  requestPasswordReset: (email: string) =>
    apiRequest<MessageResponse>('/api/users/password-reset', { method: 'POST', body: { email }, auth: false }),
  confirmPasswordReset: (token: string) =>
    apiRequest<PasswordResponse>('/api/users/password-reset/confirmation', {
      method: 'POST',
      body: { token },
      auth: false,
    }),
  profile: () => apiRequest<UserProfile>('/api/users/me'),
  usage: () => apiRequest<Usage>('/api/users/me/usage'),
}

export const questionsApi = {
  /** Asks a question; the model can only be chosen by administrators. */
  ask: (question: string, model?: string) =>
    apiRequest<AnswerResponse>('/api/questions', {
      method: 'POST',
      body: model ? { question, model } : { question },
    }),
}
