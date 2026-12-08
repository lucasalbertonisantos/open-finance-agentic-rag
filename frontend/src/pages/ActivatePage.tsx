import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import { usersApi } from '../api/endpoints'
import { Alert } from '../components/Alert'
import { GeneratedPassword } from '../components/GeneratedPassword'
import { errorMessage } from '../utils/errorMessages'

/**
 * Confirms a registration with the code sent by email. Coming from the signup the email is
 * known; coming from the email it can be typed, so the page logs in right after.
 */
export function ActivatePage() {
  const location = useLocation()
  const signupEmail = (location.state as { email?: string } | null)?.email
  const [email, setEmail] = useState(signupEmail ?? '')
  const [code, setCode] = useState('')
  const [password, setPassword] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSending(true)
    try {
      setPassword((await usersApi.activate(code.trim())).password)
    } catch (failure) {
      setError(errorMessage(failure))
    } finally {
      setSending(false)
    }
  }

  if (password !== null) {
    return (
      <div className="card narrow">
        <h1>Conta ativada</h1>
        <GeneratedPassword password={password} email={email.trim() || undefined} />
      </div>
    )
  }

  return (
    <div className="card narrow">
      <h1>Ativar conta</h1>
      {signupEmail !== undefined && (
        <Alert kind="info">
          Enviamos um código para <strong>{signupEmail}</strong>. Ele vale por 30 minutos. Confira também a caixa de
          spam.
        </Alert>
      )}
      {error !== null && <Alert kind="error">{error}</Alert>}
      <form onSubmit={(event) => void submit(event)}>
        <label>
          Código recebido por email
          <input type="text" required maxLength={100} autoComplete="one-time-code" value={code} onChange={(e) => setCode(e.target.value)} />
        </label>
        {signupEmail === undefined && (
          <label>
            Email da conta (opcional, para entrar em seguida)
            <input type="email" autoComplete="username" maxLength={254} value={email} onChange={(e) => setEmail(e.target.value)} />
          </label>
        )}
        <button type="submit" disabled={sending}>
          {sending ? 'Ativando…' : 'Ativar'}
        </button>
      </form>
      <p className="links">
        <Link to="/cadastro">Não recebi: pedir novo código</Link>
      </p>
    </div>
  )
}
