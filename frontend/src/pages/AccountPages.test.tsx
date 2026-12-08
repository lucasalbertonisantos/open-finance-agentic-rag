import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { admin, fakeApi, tokens, usage, user } from '../test/fakeApi'
import { renderApp } from '../test/renderApp'

describe('signup and activation', () => {
  it('creates the account, shows the generated password and logs in with it', async () => {
    const api = fakeApi({
      'POST /api/users': { status: 202, body: { message: 'sent' } },
      'POST /api/users/activation': { status: 200, body: { password: 'Generated-Pass-123', message: 'ok' } },
      'POST /api/auth/login': { status: 200, body: tokens(1) },
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
    })
    const writeText = vi.fn().mockResolvedValue(undefined)
    renderApp('/cadastro')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Nome'), 'Ana')
    await userEvent.type(screen.getByLabelText('Data de nascimento'), '1990-05-20')
    await userEvent.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(await screen.findByText('ana@example.com')).toBeInTheDocument()
    expect(api.calls('POST /api/users')[0].body).toEqual({ email: 'ana@example.com', name: 'Ana', birthDate: '1990-05-20' })

    await userEvent.type(screen.getByLabelText('Código recebido por email'), ' abc123 ')
    await userEvent.click(screen.getByRole('button', { name: 'Ativar' }))

    expect(await screen.findByTestId('password')).toHaveTextContent('Generated-Pass-123')
    expect(api.calls('POST /api/users/activation')[0].body).toEqual({ token: 'abc123' })
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true })
    await userEvent.click(screen.getByRole('button', { name: 'Copiar' }))
    expect(writeText).toHaveBeenCalledWith('Generated-Pass-123')
    expect(screen.getByRole('button', { name: 'Copiada' })).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Entrar e fazer uma pergunta' }))
    expect(await screen.findByLabelText('Sua pergunta sobre o Open Finance Brasil')).toBeInTheDocument()
    expect(api.calls('POST /api/auth/login')[0].body).toEqual({ email: 'ana@example.com', password: 'Generated-Pass-123' })
  })

  it('activates with the code of the email, asking the email to log in right after', async () => {
    fakeApi({
      'POST /api/users/activation': { status: 200, body: { password: 'Generated-Pass-123', message: 'ok' } },
      'POST /api/auth/login': { status: 401, body: { error: 'INVALID_CREDENTIALS' } },
    })
    renderApp('/ativar')

    await userEvent.type(screen.getByLabelText('Código recebido por email'), 'abc123')
    await userEvent.type(screen.getByLabelText(/Email da conta/), 'ana@example.com')
    await userEvent.click(screen.getByRole('button', { name: 'Ativar' }))
    await userEvent.click(await screen.findByRole('button', { name: 'Entrar e fazer uma pergunta' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Email ou senha incorretos.')
    expect(screen.getByTestId('password')).toHaveTextContent('Generated-Pass-123')
  })

  it('sends to the login when the email of the activation is unknown', async () => {
    fakeApi({ 'POST /api/users/activation': { status: 200, body: { password: 'Generated-Pass-123', message: 'ok' } } })
    renderApp('/ativar')

    await userEvent.type(screen.getByLabelText('Código recebido por email'), 'abc123')
    await userEvent.click(screen.getByRole('button', { name: 'Ativar' }))

    expect(await screen.findByRole('link', { name: 'Ir para o login' })).toHaveAttribute('href', '/login')
  })

  it('shows the errors of signup and activation', async () => {
    fakeApi({
      'POST /api/users': { status: 400, body: { error: 'INVALID_USER_DATA' } },
      'POST /api/users/activation': { status: 400, body: { error: 'INVALID_TOKEN' } },
    })
    renderApp('/cadastro')

    await userEvent.type(screen.getByLabelText('Email'), 'kid@example.com')
    await userEvent.type(screen.getByLabelText('Nome'), 'Kid')
    await userEvent.type(screen.getByLabelText('Data de nascimento'), '2015-01-01')
    await userEvent.click(screen.getByRole('button', { name: 'Criar conta' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('18 anos')

    await userEvent.click(screen.getByRole('link', { name: 'Já tenho conta' }))
    await userEvent.click(await screen.findByRole('link', { name: 'Tenho um código de ativação' }))
    await userEvent.type(screen.getByLabelText('Código recebido por email'), 'old')
    await userEvent.click(screen.getByRole('button', { name: 'Ativar' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Código inválido ou expirado.')
  })
})

describe('password reset', () => {
  it('sends the code and shows the new password', async () => {
    const api = fakeApi({
      'POST /api/users/password-reset': { status: 202, body: { message: 'sent' } },
      'POST /api/users/password-reset/confirmation': [
        { status: 400, body: { error: 'INVALID_TOKEN' } },
        { status: 200, body: { password: 'New-Pass-456', message: 'ok' } },
      ],
    })
    renderApp('/nova-senha')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.click(screen.getByRole('button', { name: 'Enviar código' }))
    const code = await screen.findByLabelText('Código recebido por email')
    expect(api.calls('POST /api/users/password-reset')[0].body).toEqual({ email: 'ana@example.com' })

    await userEvent.type(code, 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Gerar nova senha' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Código inválido')

    await userEvent.clear(code)
    await userEvent.type(code, 'right')
    await userEvent.click(screen.getByRole('button', { name: 'Gerar nova senha' }))
    expect(await screen.findByTestId('password')).toHaveTextContent('New-Pass-456')
    expect(screen.getByRole('button', { name: 'Entrar e fazer uma pergunta' })).toBeInTheDocument()
  })

  it('goes straight to the code for who already has it', async () => {
    const api = fakeApi({
      'POST /api/users/password-reset/confirmation': { status: 200, body: { password: 'New-Pass-456', message: 'ok' } },
    })
    renderApp('/nova-senha')

    await userEvent.click(screen.getByRole('button', { name: 'Já tenho um código' }))
    expect(screen.queryByText(/Se o email tiver uma conta/)).not.toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Código recebido por email'), 'right')
    await userEvent.click(screen.getByRole('button', { name: 'Gerar nova senha' }))

    expect(await screen.findByTestId('password')).toHaveTextContent('New-Pass-456')
    expect(screen.getByRole('link', { name: 'Ir para o login' })).toBeInTheDocument()
    expect(api.calls('POST /api/users/password-reset')).toHaveLength(0)
  })
})

describe('account page', () => {
  it('shows the profile and the usage of the month', async () => {
    fakeApi({
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
    })
    renderApp('/conta', { loggedIn: true })

    expect(await screen.findByText('Perguntas: 3 de 30')).toBeInTheDocument()
    expect(screen.getByText('20/05/1990')).toBeInTheDocument()
    expect(screen.getByText('Usuário')).toBeInTheDocument()
    expect(screen.getByText('Outras chamadas à API: 10 de 100')).toBeInTheDocument()
    expect(screen.getByText('Os limites renovam em 01/01/2027.')).toBeInTheDocument()
  })

  it('tells an administrator there is no individual limit and shows usage errors', async () => {
    fakeApi({
      'GET /api/users/me': { status: 200, body: admin },
      'GET /api/users/me/usage': { status: 429, body: { error: 'TOO_MANY_REQUESTS' } },
    })
    renderApp('/conta', { loggedIn: true })

    expect(await screen.findByRole('alert')).toHaveTextContent('Muitas tentativas')
    expect(screen.getByText('Administrador')).toBeInTheDocument()
  })

  it('shows a page for unknown addresses', () => {
    fakeApi({})
    renderApp('/nao-existe')

    expect(screen.getByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument()
  })
})
