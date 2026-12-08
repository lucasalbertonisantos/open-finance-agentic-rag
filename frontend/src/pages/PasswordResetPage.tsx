import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { usersApi } from '../api/endpoints'
import { Alert } from '../components/Alert'
import { GeneratedPassword } from '../components/GeneratedPassword'
import { useI18n } from '../i18n/useI18n'
import { errorMessage } from '../utils/errorMessages'

/**
 * Two steps: ask for a code by email, then confirm it to receive a new generated password. Who
 * comes from the email with the code goes straight to the second step.
 */
export function PasswordResetPage() {
  const { t } = useI18n()
  const [step, setStep] = useState<'email' | 'code'>('email')
  const [email, setEmail] = useState('')
  const [code, setCode] = useState('')
  const [password, setPassword] = useState<string | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [sending, setSending] = useState(false)

  async function run(action: () => Promise<void>) {
    setError(null)
    setSending(true)
    try {
      await action()
    } catch (failure) {
      setError(failure)
    } finally {
      setSending(false)
    }
  }

  function requestCode(event: FormEvent) {
    event.preventDefault()
    void run(async () => {
      await usersApi.requestPasswordReset(email.trim())
      setStep('code')
    })
  }

  function confirm(event: FormEvent) {
    event.preventDefault()
    void run(async () => setPassword((await usersApi.confirmPasswordReset(code.trim())).password))
  }

  if (password !== null) {
    return (
      <div className="card narrow">
        <h1>{t.reset.done}</h1>
        <GeneratedPassword password={password} email={email.trim() || undefined} />
      </div>
    )
  }

  return (
    <div className="card narrow">
      <h1>{t.reset.heading}</h1>
      {error !== null && <Alert kind="error">{errorMessage(error, t)}</Alert>}
      {step === 'email' ? (
        <form onSubmit={requestCode}>
          <p className="muted">{t.reset.lead}</p>
          <label>
            {t.reset.email}
            <input type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
          </label>
          <button type="submit" disabled={sending}>
            {sending ? t.reset.sending : t.reset.submit}
          </button>
          <button type="button" className="link-button" onClick={() => setStep('code')}>
            {t.reset.haveCode}
          </button>
        </form>
      ) : (
        <form onSubmit={confirm}>
          {email.trim() !== '' && (
            <Alert kind="info">{t.reset.sent}</Alert>
          )}
          <label>
            {t.reset.code}
            <input type="text" required maxLength={100} autoComplete="one-time-code" value={code} onChange={(e) => setCode(e.target.value)} />
          </label>
          <button type="submit" disabled={sending}>
            {sending ? t.reset.confirming : t.reset.confirm}
          </button>
        </form>
      )}
      <p className="links">
        <Link to="/login">{t.reset.back}</Link>
      </p>
    </div>
  )
}
