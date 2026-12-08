import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { usersApi } from '../api/endpoints'
import { Alert } from '../components/Alert'
import { GeneratedPassword } from '../components/GeneratedPassword'
import { errorMessage } from '../utils/errorMessages'

/**
 * Two steps: ask for a code by email, then confirm it to receive a new generated password. Who
 * comes from the email with the code goes straight to the second step.
 */
export function PasswordResetPage() {
  const [step, setStep] = useState<'email' | 'code'>('email')
  const [email, setEmail] = useState('')
  const [code, setCode] = useState('')
  const [password, setPassword] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  async function run(action: () => Promise<void>) {
    setError(null)
    setSending(true)
    try {
      await action()
    } catch (failure) {
      setError(errorMessage(failure))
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
        <h1>Nova senha</h1>
        <GeneratedPassword password={password} email={email.trim() || undefined} />
      </div>
    )
  }

  return (
    <div className="card narrow">
      <h1>Esqueci a senha</h1>
      {error !== null && <Alert kind="error">{error}</Alert>}
      {step === 'email' ? (
        <form onSubmit={requestCode}>
          <p className="muted">Enviaremos um código para o seu email. A senha atual continua valendo até você confirmar.</p>
          <label>
            Email
            <input type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
          </label>
          <button type="submit" disabled={sending}>
            {sending ? 'Enviando…' : 'Enviar código'}
          </button>
          <button type="button" className="link-button" onClick={() => setStep('code')}>
            Já tenho um código
          </button>
        </form>
      ) : (
        <form onSubmit={confirm}>
          {email.trim() !== '' && (
            <Alert kind="info">Se o email tiver uma conta, você vai receber um código em instantes.</Alert>
          )}
          <label>
            Código recebido por email
            <input type="text" required maxLength={100} autoComplete="one-time-code" value={code} onChange={(e) => setCode(e.target.value)} />
          </label>
          <button type="submit" disabled={sending}>
            {sending ? 'Confirmando…' : 'Gerar nova senha'}
          </button>
        </form>
      )}
      <p className="links">
        <Link to="/login">Voltar ao login</Link>
      </p>
    </div>
  )
}
