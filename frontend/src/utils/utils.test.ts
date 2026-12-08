import { describe, expect, it } from 'vitest'
import { ApiError } from '../api/httpClient'
import { errorMessage } from './errorMessages'
import { formatDate, formatNumber, joinLines } from './format'

describe('errorMessage', () => {
  it('translates the error codes of the backend', () => {
    expect(errorMessage(new ApiError(401, 'INVALID_CREDENTIALS', ''))).toBe('Email ou senha incorretos.')
    expect(errorMessage(new ApiError(429, 'USAGE_LIMIT_EXCEEDED', ''))).toContain('limite do mês')
  })

  it('falls back to a generic message', () => {
    expect(errorMessage(new ApiError(500, 'HTTP_500', ''))).toBe('Algo deu errado. Tente novamente.')
    expect(errorMessage(new Error('boom'))).toBe('Algo deu errado. Tente novamente.')
  })
})

describe('format', () => {
  it('formats dates without moving them to another day', () => {
    expect(formatDate('2027-01-01')).toBe('01/01/2027')
    expect(formatDate('2026-12-01T23:59:59Z')).toBe('01/12/2026')
  })

  it('joins the lines of a PDF passage', () => {
    expect(joinLines('As instituições devem\n  prestar ao cliente \n\nas informações')).toBe(
      'As instituições devem prestar ao cliente as informações',
    )
  })

  it('formats numbers as in Brazil', () => {
    expect(formatNumber(12345)).toBe('12.345')
  })
})
