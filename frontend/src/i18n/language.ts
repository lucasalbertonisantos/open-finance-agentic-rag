/** Languages of the interface. */
export type Language = 'pt' | 'en'

/** Key of the language chosen by the user in localStorage. */
export const LANGUAGE_KEY = 'openfinance.language'

/**
 * Gives the language to show: the one the user chose before, otherwise Portuguese for a browser
 * in Portuguese and English for any other language.
 *
 * @returns the language of the interface
 */
export function detectLanguage(): Language {
  const chosen = localStorage.getItem(LANGUAGE_KEY)
  if (chosen === 'pt' || chosen === 'en') {
    return chosen
  }
  const browser = navigator.languages?.[0] ?? navigator.language ?? ''
  return browser.toLowerCase().startsWith('pt') ? 'pt' : 'en'
}

/**
 * Keeps the language chosen by the user for the next visits.
 *
 * @param language chosen language
 */
export function storeLanguage(language: Language): void {
  localStorage.setItem(LANGUAGE_KEY, language)
}

/** Locale of each language, for dates and numbers. */
export const LOCALES: Record<Language, string> = { pt: 'pt-BR', en: 'en-US' }
