import { LOCALES, type Language } from '../i18n/language'

/**
 * Formats an ISO date (2026-12-01) or date-time without time zone shifts: 01/12/2026 in
 * Portuguese, Dec 1, 2026 in English.
 */
export function formatDate(iso: string, language: Language): string {
  const [year, month, day] = iso.slice(0, 10).split('-')
  if (language === 'pt') {
    return `${day}/${month}/${year}`
  }
  return new Date(Date.UTC(Number(year), Number(month) - 1, Number(day))).toLocaleDateString(LOCALES.en, {
    timeZone: 'UTC',
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  })
}

/** Joins the lines of a text taken from a PDF, which keeps the line breaks of the page. */
export function joinLines(text: string): string {
  return text
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
    .join(' ')
}

/** Formats a number with the separators of the language: 12.345 in Portuguese, 12,345 in English. */
export function formatNumber(value: number, language: Language): string {
  return value.toLocaleString(LOCALES[language])
}
