import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { setBrowserLanguages } from '../test/browserLanguage'
import { admin, fakeApi, usage } from '../test/fakeApi'
import { renderApp } from '../test/renderApp'
import { LANGUAGE_KEY } from './language'

describe('language of the interface', () => {
  it('shows Portuguese to a browser in Portuguese', () => {
    renderApp('/')

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Pergunte sobre o Open Finance Brasil')
    expect(screen.getByRole('combobox', { name: 'Idioma' })).toHaveValue('pt')
    expect(document.documentElement.lang).toBe('pt-BR')
    expect(screen.getByText('Desenvolvido por')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Albertoni' })).toHaveAttribute('href', 'https://albertoni.com.br/pt-br/')
  })

  it('shows English to a browser in any other language', () => {
    setBrowserLanguages(['es-ES', 'es'])
    renderApp('/')

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Ask about Open Finance Brasil')
    expect(screen.getByRole('link', { name: 'Sign up and try it' })).toBeInTheDocument()
    expect(document.documentElement.lang).toBe('en-US')
    expect(document.title).toContain('answers with sources')
    expect(screen.getByText('Developed by')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Albertoni' })).toHaveAttribute('href', 'https://albertoni.com.br/en/')
  })

  it('changes the language in the header and keeps the choice for the next visit', async () => {
    const { unmount } = renderApp('/login')

    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Idioma' }), 'en')

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(screen.getByLabelText('Password')).toBeInTheDocument()
    expect(localStorage.getItem(LANGUAGE_KEY)).toBe('en')

    unmount()
    renderApp('/login')
    expect(screen.getByRole('combobox', { name: 'Language' })).toHaveValue('en')
  })

  it('follows a choice of Portuguese on a browser in English', () => {
    setBrowserLanguages(['en-US'])
    localStorage.setItem(LANGUAGE_KEY, 'pt')
    renderApp('/')

    expect(screen.getByRole('link', { name: 'Criar conta e testar' })).toBeInTheDocument()
  })

  it('asks and shows the answer in English', async () => {
    setBrowserLanguages(['en-GB'])
    fakeApi({
      'GET /api/users/me': { status: 200, body: admin },
      'GET /api/users/me/usage': { status: 200, body: usage },
      'POST /api/questions': {
        status: 200,
        body: {
          answer: 'The term must be **compatible** with the purposes.',
          model: 'claude-haiku-5-5',
          truncated: true,
          usage: { inputTokens: 5890, outputTokens: 900 },
          citations: [
            { document: 'RES', documentName: 'Resolução Conjunta nº 1/2020', version: 'v10', section: 'Art. 10', citedText: 'prazo' },
          ],
        },
      },
    })
    renderApp('/perguntar', { loggedIn: true })

    expect(await screen.findByText(/The documents are in Portuguese/)).toBeInTheDocument()
    expect(screen.getByLabelText('Model')).toHaveDisplayValue('Automatic')
    await userEvent.click(screen.getByRole('button', { name: 'How long is a consent valid?' }))
    expect(screen.getByText('28/2000 · Ctrl+Enter sends')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Ask' }))

    const exchange = (await screen.findByRole('heading', { name: 'How long is a consent valid?' })).closest('article')!
    expect(within(exchange).getByText(/Answered by claude-haiku-5-5/)).toBeInTheDocument()
    expect(within(exchange).getByText(/5,890 input tokens, 900 output/)).toBeInTheDocument()
    expect(within(exchange).getByText(/The answer was cut/)).toBeInTheDocument()
    expect(within(exchange).getByRole('heading', { name: 'Sources (1)' })).toBeInTheDocument()
  })

  it('shows the account in English', async () => {
    setBrowserLanguages(['en-US'])
    fakeApi({
      'GET /api/users/me': { status: 200, body: admin },
      'GET /api/users/me/usage': { status: 200, body: usage },
    })
    renderApp('/conta', { loggedIn: true })

    expect(await screen.findByText(/The limits renew on Jan 1, 2027/)).toBeInTheDocument()
    expect(screen.getByText('Administrator')).toBeInTheDocument()
    expect(screen.getByText(/Questions: 3 of 30/)).toBeInTheDocument()
  })
})
