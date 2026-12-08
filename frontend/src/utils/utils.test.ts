import { describe, expect, it } from 'vitest'
import { ApiError } from '../api/httpClient'
import { MESSAGES } from '../i18n/messages'
import { errorMessage } from './errorMessages'
import { formatDate, formatNumber, joinLines } from './format'

describe('errorMessage', () => {
  it('translates the error codes of the backend', () => {
    expect(errorMessage(new ApiError(401, 'INVALID_CREDENTIALS', ''), MESSAGES.pt)).toBe('Email ou senha incorretos.')
    expect(errorMessage(new ApiError(429, 'USAGE_LIMIT_EXCEEDED', ''), MESSAGES.pt)).toContain('limite do mês')
    expect(errorMessage(new ApiError(401, 'INVALID_CREDENTIALS', ''), MESSAGES.en)).toBe('Wrong email or password.')
  })

  it('falls back to a generic message', () => {
    expect(errorMessage(new ApiError(500, 'HTTP_500', ''), MESSAGES.pt)).toBe('Algo deu errado. Tente novamente.')
    expect(errorMessage(new Error('boom'), MESSAGES.pt)).toBe('Algo deu errado. Tente novamente.')
    expect(errorMessage(new Error('boom'), MESSAGES.en)).toBe('Something went wrong. Try again.')
  })

  it('has a message in English for every code in Portuguese', () => {
    expect(Object.keys(MESSAGES.en.errors.codes).sort()).toEqual(Object.keys(MESSAGES.pt.errors.codes).sort())
  })
})

describe('format', () => {
  it('formats dates without moving them to another day', () => {
    expect(formatDate('2027-01-01', 'pt')).toBe('01/01/2027')
    expect(formatDate('2026-12-01T23:59:59Z', 'pt')).toBe('01/12/2026')
    expect(formatDate('2026-12-01T23:59:59Z', 'en')).toBe('Dec 1, 2026')
  })

  it('joins the lines of a PDF passage', () => {
    expect(joinLines('As instituições devem\n  prestar ao cliente \n\nas informações')).toBe(
      'As instituições devem prestar ao cliente as informações',
    )
  })

  it('formats numbers with the separators of the language', () => {
    expect(formatNumber(12345, 'pt')).toBe('12.345')
    expect(formatNumber(12345, 'en')).toBe('12,345')
  })
})
