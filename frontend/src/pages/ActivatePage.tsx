import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import { usersApi } from '../api/endpoints'
import { Alert } from '../components/Alert'
import { GeneratedPassword } from '../components/GeneratedPassword'
import { useI18n } from '../i18n/useI18n'
import { errorMessage } from '../utils/errorMessages'

/**
 * Confirms a registration with the code sent by email. Coming from the signup the email is
 * known; coming from the email it can be typed, so the page logs in right after.
 */
export function ActivatePage() {
  const location = useLocation()
  const { t } = useI18n()
  const signupEmail = (location.state as { email?: string } | null)?.email
  const [email, setEmail] = useState(signupEmail ?? '')
  const [code, setCode] = useState('')
  const [password, setPassword] = useState<string | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [sending, setSending] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSending(true)
    try {
      setPassword((await usersApi.activate(code.trim())).password)
    } catch (failure) {
      setError(failure)
    } finally {
      setSending(false)
    }
  }

  if (password !== null) {
    return (
      <div className="card narrow">
        <h1>{t.activate.done}</h1>
        <GeneratedPassword password={password} email={email.trim() || undefined} />
      </div>
    )
  }

  return (
    <div className="card narrow">
      <h1>{t.activate.heading}</h1>
      {signupEmail !== undefined && (
        <Alert kind="info">{t.activate.sent(signupEmail)}</Alert>
      )}
      {error !== null && <Alert kind="error">{errorMessage(error, t)}</Alert>}
      <form onSubmit={(event) => void submit(event)}>
        <label>
          {t.activate.code}
          <input type="text" required maxLength={100} autoComplete="one-time-code" value={code} onChange={(e) => setCode(e.target.value)} />
        </label>
        {signupEmail === undefined && (
          <label>
            {t.activate.email}
            <input type="email" autoComplete="username" maxLength={254} value={email} onChange={(e) => setEmail(e.target.value)} />
          </label>
        )}
        <button type="submit" disabled={sending}>
          {sending ? t.activate.sending : t.activate.submit}
        </button>
      </form>
      <p className="links">
        <Link to="/cadastro">{t.activate.resend}</Link>
      </p>
    </div>
  )
}
