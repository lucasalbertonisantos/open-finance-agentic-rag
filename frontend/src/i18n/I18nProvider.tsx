import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { I18nContext } from './i18nContext'
import { detectLanguage, LOCALES, storeLanguage, type Language } from './language'
import { MESSAGES } from './messages'

/**
 * Keeps the language of the whole interface: Portuguese for a browser in Portuguese, English for
 * any other, until the user picks one in the header.
 */
export function I18nProvider({ children }: { children: ReactNode }) {
  const [language, setCurrent] = useState<Language>(detectLanguage)

  useEffect(() => {
    // Screen readers and the browser translator read the language of the page
    document.documentElement.lang = LOCALES[language]
    document.title = MESSAGES[language].title
  }, [language])

  const setLanguage = useCallback((chosen: Language) => {
    storeLanguage(chosen)
    setCurrent(chosen)
  }, [])

  const value = useMemo(() => ({ language, t: MESSAGES[language], setLanguage }), [language, setLanguage])
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>
}
