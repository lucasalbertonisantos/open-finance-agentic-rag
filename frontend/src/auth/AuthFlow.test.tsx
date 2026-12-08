import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { fakeApi, tokens, usage, user } from '../test/fakeApi'
import { renderApp } from '../test/renderApp'
import { SESSION_HINT_KEY, maySessionExist } from './session'

describe('login and session', () => {
  it('sends an anonymous user to the login and back to the page after it', async () => {
    const api = fakeApi({
      'POST /api/auth/login': { status: 200, body: tokens(1) },
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
    })
    renderApp('/conta')

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Email'), ' ana@example.com ')
    await userEvent.type(screen.getByLabelText('Senha'), 'secret')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('heading', { name: 'Minha conta' })).toBeInTheDocument()
    // Without refreshTokenInBody: the refresh token comes in the HttpOnly cookie
    expect(api.calls('POST /api/auth/login')[0].body).toEqual({ email: 'ana@example.com', password: 'secret' })
    expect(screen.getByText('Ana', { selector: '.user-name' })).toBeInTheDocument()
  })

  it('goes to the questions after a login from the login page', async () => {
    fakeApi({
      'POST /api/auth/login': { status: 200, body: tokens(1) },
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
    })
    renderApp('/login')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Senha'), 'secret')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByLabelText('Sua pergunta sobre o Open Finance Brasil')).toBeInTheDocument()
  })

  it('shows the error of a wrong password', async () => {
    fakeApi({ 'POST /api/auth/login': { status: 401, body: { error: 'INVALID_CREDENTIALS' } } })
    renderApp('/login')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Senha'), 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Email ou senha incorretos.')
  })

  it('does not keep a half session when the profile cannot be read after the login', async () => {
    fakeApi({
      'POST /api/auth/login': { status: 200, body: tokens(1) },
      'GET /api/users/me': { status: 500 },
    })
    renderApp('/login')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Senha'), 'secret')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toBeInTheDocument()
    expect(maySessionExist()).toBe(false)
  })

  it('restores the session after a page reload with the refresh cookie', async () => {
    const api = fakeApi({
      'POST /api/auth/refresh': { status: 200, body: tokens(2) },
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
    })
    localStorage.setItem(SESSION_HINT_KEY, '1')
    renderApp('/conta')

    expect(screen.getByText('Carregando…')).toBeInTheDocument()
    expect(await screen.findByRole('heading', { name: 'Minha conta' })).toBeInTheDocument()
    expect(api.calls('POST /api/auth/refresh')).toHaveLength(1)
    expect(api.calls('GET /api/users/me')[0].authorization).toBe('Bearer access-2')
  })

  it('goes to the login with a notice when the session expired', async () => {
    fakeApi({ 'POST /api/auth/refresh': { status: 401, body: { error: 'INVALID_TOKEN' } } })
    localStorage.setItem(SESSION_HINT_KEY, '1')
    renderApp('/perguntar')

    expect(await screen.findByText('Sua sessão expirou. Entre novamente.')).toBeInTheDocument()
  })

  it('shows the home page to a visitor without calling the API', async () => {
    const api = fakeApi({})
    renderApp('/')

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Pergunte sobre o Open Finance Brasil')
    expect(screen.getByRole('link', { name: 'Criar conta e testar' })).toHaveAttribute('href', '/cadastro')
    expect(screen.getByRole('link', { name: 'Entrar' })).toHaveAttribute('href', '/login')
    expect(api.requests).toHaveLength(0)
  })

  it('leads a logged-in user from the home page to the questions', async () => {
    fakeApi({ 'GET /api/users/me': { status: 200, body: user } })
    renderApp('/', { loggedIn: true })

    expect(await screen.findByRole('link', { name: 'Fazer uma pergunta' })).toHaveAttribute('href', '/perguntar')
    expect(screen.queryByText('Como testar em 2 minutos')).not.toBeInTheDocument()
  })

  it('logs out, ending the session in the backend', async () => {
    const api = fakeApi({
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
      'POST /api/auth/logout': { status: 204 },
    })
    renderApp('/perguntar', { loggedIn: true })

    await userEvent.click(await screen.findByRole('button', { name: 'Sair' }))

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
    expect(screen.queryByText('Sua sessão expirou. Entre novamente.')).not.toBeInTheDocument()
    // No body: the browser sends the cookie, and the backend revokes it
    await waitFor(() => expect(api.calls('POST /api/auth/logout')).toHaveLength(1))
    expect(api.calls('POST /api/auth/logout')[0].body).toBeUndefined()
    expect(maySessionExist()).toBe(false)
  })

  it('sends a logged-in user away from the login page', async () => {
    fakeApi({
      'GET /api/users/me': { status: 200, body: user },
      'GET /api/users/me/usage': { status: 200, body: usage },
    })
    renderApp('/login', { loggedIn: true })

    expect(await screen.findByLabelText('Sua pergunta sobre o Open Finance Brasil')).toBeInTheDocument()
  })
})
