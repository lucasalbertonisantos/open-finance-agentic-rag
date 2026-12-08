import { ApiError } from '../api/httpClient'

/** Messages shown to the user for each error code of the backend. */
const MESSAGES: Record<string, string> = {
  INVALID_CREDENTIALS: 'Email ou senha incorretos.',
  INVALID_TOKEN: 'Código inválido ou expirado. Peça um novo código.',
  INVALID_REQUEST: 'Verifique os campos preenchidos.',
  INVALID_USER_DATA: 'Dados inválidos. É preciso ter 18 anos ou mais para criar a conta.',
  EMAIL_UNAVAILABLE: 'Não foi possível enviar o email agora. Tente novamente em alguns minutos.',
  TOO_MANY_REQUESTS: 'Muitas tentativas seguidas. Aguarde um pouco e tente de novo.',
  USAGE_LIMIT_EXCEEDED: 'Você atingiu o limite do mês. Os limites renovam no dia 1º.',
  SERVICE_LIMIT_REACHED: 'O serviço atingiu o limite de perguntas deste mês. Tente novamente no próximo mês.',
  MODEL_UNAVAILABLE: 'O modelo de IA está indisponível agora. Tente novamente em instantes.',
  ANSWER_REFUSED: 'O modelo se recusou a responder esta pergunta.',
  MODEL_CHOICE_FORBIDDEN: 'Somente administradores podem escolher o modelo.',
  UNSUPPORTED_MODEL: 'Modelo não suportado.',
  SESSION_EXPIRED: 'Sua sessão expirou. Entre novamente.',
  NETWORK_ERROR: 'Não foi possível conectar ao servidor. Verifique sua internet.',
}

const FALLBACK = 'Algo deu errado. Tente novamente.'

/** Turns any error into a message for the user. */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return MESSAGES[error.code] ?? FALLBACK
  }
  return FALLBACK
}
