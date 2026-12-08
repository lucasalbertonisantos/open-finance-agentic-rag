import { screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { DOCUMENTS } from '../data/documents'
import { MESSAGES } from '../i18n/messages'
import { setBrowserLanguages } from '../test/browserLanguage'
import { renderApp } from '../test/renderApp'

describe('documents on the home page', () => {
  it('lists the 10 indexed documents with their official pages and what is left out', () => {
    renderApp('/')

    const section = screen.getByRole('region', { name: 'Documentos usados' })
    const links = within(section).getAllByRole('link')
    expect(links).toHaveLength(10)
    expect(within(section).getByRole('link', { name: 'Resolução Conjunta nº 1/2020' })).toHaveAttribute(
      'href',
      expect.stringContaining('bcb.gov.br'),
    )
    expect(within(section).getByRole('link', { name: 'API Consents - Open Finance Brasil' })).toHaveAttribute(
      'href',
      'https://github.com/OpenBanking-Brasil/api-consents',
    )
    expect(within(section).getByRole('heading', { name: 'Manuais (Instruções Normativas BCB)' })).toBeInTheDocument()
    expect(within(section).getByText(/Ficam de fora, por enquanto, as outras APIs/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: '10 documentos oficiais' })).toHaveAttribute('href', '#documentos')
  })

  it('shows the list in English too', () => {
    setBrowserLanguages(['en-US'])
    renderApp('/')

    const section = screen.getByRole('region', { name: 'Documents used' })
    expect(within(section).getAllByRole('link')).toHaveLength(10)
    expect(within(section).getByText(/Not covered for now/)).toBeInTheDocument()
  })

  it('describes every document in both languages', () => {
    for (const document of DOCUMENTS) {
      expect(MESSAGES.pt.home.documentDescriptions[document.code], document.code).toBeTruthy()
      expect(MESSAGES.en.home.documentDescriptions[document.code], document.code).toBeTruthy()
    }
    expect(new Set(DOCUMENTS.map((document) => document.code)).size).toBe(10)
  })
})
