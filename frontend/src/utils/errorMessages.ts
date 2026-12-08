import { ApiError } from '../api/httpClient'
import type { Messages } from '../i18n/messages'

/**
 * Turns any error into a message for the user, in the language of the texts given.
 *
 * @param error the error caught
 * @param t texts of the interface
 * @returns the message to show
 */
export function errorMessage(error: unknown, t: Messages): string {
  if (error instanceof ApiError) {
    return t.errors.codes[error.code] ?? t.errors.fallback
  }
  return t.errors.fallback
}
