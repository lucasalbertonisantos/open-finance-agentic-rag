// Shapes of the backend API, as in its DTOs. Dates come as ISO strings.

export interface TokenResponse {
  accessToken: string
  tokenType: string
  /** Seconds until the access token expires. */
  expiresIn: number
  /** Only for scripts that ask for it; the site gets it in an HttpOnly cookie instead. */
  refreshToken?: string
}

export interface ErrorResponse {
  error: string
  message?: string
}

export interface MessageResponse {
  message: string
}

export interface PasswordResponse {
  password: string
  message: string
}

export type UserRole = 'USER' | 'ADMIN'

export interface UserProfile {
  email: string
  name: string
  birthDate: string
  role: UserRole
  registeredAt: string
}

export interface Usage {
  periodStart: string
  renewsOn: string
  queries: number
  queryLimit: number
  otherCalls: number
  otherLimit: number
}

export interface Citation {
  document: string
  documentName: string
  version: string
  section: string
  citedText: string
}

export interface TokenUsage {
  inputTokens: number
  outputTokens: number
}

export interface AnswerResponse {
  answer: string
  /** Model that answered; empty when no document was available. */
  model: string | null
  truncated: boolean
  citations: Citation[]
  /** Tokens used; only sent to administrators. */
  usage?: TokenUsage
}

export interface SignupRequest {
  email: string
  name: string
  birthDate: string
}
