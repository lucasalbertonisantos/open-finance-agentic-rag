import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { usersApi } from '../api/endpoints'
import { Alert } from '../components/Alert'
import { useI18n } from '../i18n/useI18n'
import { errorMessage } from '../utils/errorMessages'

export function SignupPage() {
  const navigate = useNavigate()
  const { t } = useI18n()
  const [email, setEmail] = useState('')
  const [name, setName] = useState('')
  const [birthDate, setBirthDate] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [sending, setSending] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSending(true)
    try {
      await usersApi.signup({ email: email.trim(), name: name.trim(), birthDate })
      navigate('/ativar', { state: { email: email.trim() } })
    } catch (failure) {
      setError(failure)
      setSending(false)
    }
  }

  return (
    <div className="card narrow">
      <h1>{t.signup.heading}</h1>
      <p className="muted">{t.signup.lead}</p>
      {error !== null && <Alert kind="error">{errorMessage(error, t)}</Alert>}
      <form onSubmit={(event) => void submit(event)}>
        <label>
          {t.signup.email}
          <input type="email" autoComplete="email" required maxLength={254} value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          {t.signup.name}
          <input type="text" autoComplete="name" required maxLength={100} value={name} onChange={(e) => setName(e.target.value)} />
        </label>
        <label>
          {t.signup.birthDate}
          <input type="date" required value={birthDate} onChange={(e) => setBirthDate(e.target.value)} />
        </label>
        <button type="submit" disabled={sending}>
          {sending ? t.signup.sending : t.signup.submit}
        </button>
      </form>
      <p className="links">
        <Link to="/login">{t.signup.login}</Link>
      </p>
    </div>
  )
}
