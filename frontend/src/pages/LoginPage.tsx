import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { Alert } from '../components/Alert'
import { errorMessage } from '../utils/errorMessages'

export function LoginPage() {
  const { status, sessionExpired, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const state = location.state as { from?: string; email?: string } | null
  const from = state?.from ?? '/perguntar'
  const [email, setEmail] = useState(state?.email ?? '')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  if (status === 'authenticated') {
    return <Navigate to={from} replace />
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSending(true)
    try {
      await login(email.trim(), password)
      navigate(from, { replace: true })
    } catch (failure) {
      setError(errorMessage(failure))
      setSending(false)
    }
  }

  return (
    <div className="card narrow">
      <h1>Entrar</h1>
      <p className="muted">Tire dúvidas sobre as normas, manuais e APIs do Open Finance Brasil.</p>
      {sessionExpired && error === null && <Alert kind="info">Sua sessão expirou. Entre novamente.</Alert>}
      {error !== null && <Alert kind="error">{error}</Alert>}
      <form onSubmit={(event) => void submit(event)}>
        <label>
          Email
          <input type="email" autoComplete="username" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          Senha
          <input
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>
        <button type="submit" disabled={sending}>
          {sending ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
      <p className="links">
        <Link to="/cadastro">Criar conta</Link>
        <Link to="/ativar">Tenho um código de ativação</Link>
        <Link to="/nova-senha">Esqueci a senha</Link>
      </p>
    </div>
  )
}
