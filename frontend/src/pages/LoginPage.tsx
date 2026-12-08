import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { Alert } from '../components/Alert'
import { useI18n } from '../i18n/useI18n'
import { errorMessage } from '../utils/errorMessages'

export function LoginPage() {
  const { status, sessionExpired, login } = useAuth()
  const { t } = useI18n()
  const navigate = useNavigate()
  const location = useLocation()
  const state = location.state as { from?: string; email?: string } | null
  const from = state?.from ?? '/perguntar'
  const [email, setEmail] = useState(state?.email ?? '')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<unknown>(null)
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
      setError(failure)
      setSending(false)
    }
  }

  return (
    <div className="card narrow">
      <h1>{t.login.heading}</h1>
      <p className="muted">{t.login.lead}</p>
      {sessionExpired && error === null && <Alert kind="info">{t.login.expired}</Alert>}
      {error !== null && <Alert kind="error">{errorMessage(error, t)}</Alert>}
      <form onSubmit={(event) => void submit(event)}>
        <label>
          {t.login.email}
          <input type="email" autoComplete="username" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          {t.login.password}
          <input
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>
        <button type="submit" disabled={sending}>
          {sending ? t.login.sending : t.login.submit}
        </button>
      </form>
      <p className="links">
        <Link to="/cadastro">{t.login.signup}</Link>
        <Link to="/ativar">{t.login.activation}</Link>
        <Link to="/nova-senha">{t.login.forgot}</Link>
      </p>
    </div>
  )
}
