import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach, beforeEach, vi } from 'vitest'
import { clearSession } from '../auth/session'
import { setBrowserLanguages } from './browserLanguage'

beforeEach(() => setBrowserLanguages(['pt-BR', 'pt']))

afterEach(() => {
  cleanup()
  clearSession()
  localStorage.clear()
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})
