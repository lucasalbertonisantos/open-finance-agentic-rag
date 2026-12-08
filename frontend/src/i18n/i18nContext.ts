import { createContext } from 'react'
import type { Language } from './language'
import type { Messages } from './messages'

export interface I18nContextValue {
  language: Language
  /** Texts of the interface in the current language. */
  t: Messages
  /** Changes the language and keeps the choice for the next visits. */
  setLanguage: (language: Language) => void
}

/** The language of the interface, given by I18nProvider and read with useI18n. */
export const I18nContext = createContext<I18nContextValue | null>(null)
