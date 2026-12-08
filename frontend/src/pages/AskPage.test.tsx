import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { admin, fakeApi, usage, user } from '../test/fakeApi'
import { renderApp } from '../test/renderApp'

const answer = {
  answer: 'O prazo deve ser **compatível** com as finalidades.',
  model: 'claude-haiku-5-5',
  truncated: false,
  citations: [
    {
      document: 'RES_CONJ_1',
      documentName: 'Resolução Conjunta nº 1/2020',
      version: 'v10',
      section: 'Art. 10',
      citedText: 'prazo de validade\ncompatível com as finalidades',
    },
  ],
}

async function ask(question: string) {
  const field = await screen.findByLabelText('Sua pergunta sobre o Open Finance Brasil')
  await userEvent.type(field, question)
  await userEvent.click(screen.getByRole('button', { name: 'Perguntar' }))
}

describe('AskPage', () => {
  it('shows the answer, the model and the sources, and counts the question', async () => {
    const api = fakeApi({
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
      'POST /api/questions': { status: 200, body: answer },
    })
    renderApp('/perguntar', { loggedIn: true })

    expect(await screen.findByText(/Perguntas neste mês: 3 de 30/)).toHaveTextContent('renova em 01/01/2027')
    await ask('  Qual o prazo?  ')

    const exchange = (await screen.findByRole('heading', { name: 'Qual o prazo?' })).closest('article')!
    expect(within(exchange).getByText('compatível', { selector: 'strong' })).toBeInTheDocument()
    expect(within(exchange).getByText('Respondido por claude-haiku-5-5')).toBeInTheDocument()
    expect(within(exchange).getByText('Resolução Conjunta nº 1/2020')).toBeInTheDocument()
    expect(within(exchange).getByText('prazo de validade compatível com as finalidades')).toBeInTheDocument()
    expect(within(exchange).queryByText(/tokens de entrada/)).not.toBeInTheDocument()
    expect(screen.getByText(/Perguntas neste mês: 4 de 30/)).toBeInTheDocument()
    expect(api.calls('POST /api/questions')[0].body).toEqual({ question: 'Qual o prazo?' })
    expect(screen.queryByLabelText('Modelo')).not.toBeInTheDocument()
    expect(screen.getByLabelText('Sua pergunta sobre o Open Finance Brasil')).toHaveValue('')
  })

  it('lets an administrator choose the model and see the tokens', async () => {
    const api = fakeApi({
      'GET /api/users/me': { status: 200, body: admin },
      'GET /api/users/me/usage': { status: 200, body: usage },
      'POST /api/questions': {
        status: 200,
        body: { ...answer, model: 'claude-opus-5-5', usage: { inputTokens: 5890, outputTokens: 900 } },
      },
    })
    renderApp('/perguntar', { loggedIn: true })

    await userEvent.selectOptions(await screen.findByLabelText('Modelo'), 'claude-opus-5-5')
    await ask('Qual o prazo?')

    expect(await screen.findByText(/5.890 tokens de entrada, 900 de saída/)).toBeInTheDocument()
    expect(api.calls('POST /api/questions')[0].body).toEqual({ question: 'Qual o prazo?', model: 'claude-opus-5-5' })
    expect(screen.queryByText(/Perguntas neste mês/)).not.toBeInTheDocument()
  })

  it('shows the limit error and keeps the question', async () => {
    fakeApi({
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
      'POST /api/questions': { status: 429, body: { error: 'USAGE_LIMIT_EXCEEDED' } },
    })
    renderApp('/perguntar', { loggedIn: true })

    await ask('Qual o prazo?')

    expect(await screen.findByRole('alert')).toHaveTextContent('Você atingiu o limite do mês.')
    expect(screen.getByLabelText('Sua pergunta sobre o Open Finance Brasil')).toHaveValue('Qual o prazo?')
  })

  it('warns about a cut answer, fills an example and sends with Ctrl+Enter', async () => {
    fakeApi({
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 500 },
      'POST /api/questions': { status: 200, body: { ...answer, truncated: true, citations: [], model: null } },
    })
    renderApp('/perguntar', { loggedIn: true })

    await userEvent.click(await screen.findByRole('button', { name: 'Qual o prazo de validade de um consentimento?' }))
    const field = screen.getByLabelText('Sua pergunta sobre o Open Finance Brasil')
    expect(field).toHaveValue('Qual o prazo de validade de um consentimento?')
    await userEvent.type(field, '{Control>}{Enter}{/Control}')

    expect(await screen.findByText(/A resposta foi cortada/)).toBeInTheDocument()
    expect(screen.queryByText('Fontes', { exact: false })).not.toBeInTheDocument()
    expect(screen.queryByText(/Respondido por/)).not.toBeInTheDocument()
  })

  it('shows each passage once, with every text quoted from it', async () => {
    const cite = (section: string, citedText: string) => ({
      document: 'API_CONSENTS',
      documentName: 'API Consents',
      version: '3.4.0',
      section,
      citedText,
    })
    fakeApi({
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
      'POST /api/questions': {
        status: 200,
        body: {
          ...answer,
          citations: [
            cite('Schema: CreateConsentExtensions', 'data e hora\nde expiração'),
            cite('Schema: CreateConsentExtensions', 'formato RFC-3339'),
            cite('Schema: CreateConsentExtensions', 'data e hora de expiração'),
            cite('Schema: ResponseConsentRead', 'status AUTHORISED'),
          ],
        },
      },
    })
    renderApp('/perguntar', { loggedIn: true })

    await ask('Qual o prazo?')

    const sources = await screen.findByRole('region', { name: 'Fontes' })
    expect(within(sources).getByRole('heading', { name: 'Fontes (2)' })).toBeInTheDocument()
    const items = within(sources).getAllByRole('listitem')
    expect(items).toHaveLength(2)
    expect(items[0]).toHaveTextContent('Schema: CreateConsentExtensions')
    expect(within(items[0]).getAllByText(/expiração|RFC-3339/).map((quote) => quote.textContent)).toEqual([
      'data e hora de expiração',
      'formato RFC-3339',
    ])
    expect(items[1]).toHaveTextContent('Schema: ResponseConsentRead')
  })
})

