import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { usersApi } from '../api/endpoints'
import { Alert } from '../components/Alert'
import { errorMessage } from '../utils/errorMessages'

export function SignupPage() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [name, setName] = useState('')
  const [birthDate, setBirthDate] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSending(true)
    try {
      await usersApi.signup({ email: email.trim(), name: name.trim(), birthDate })
      navigate('/ativar', { state: { email: email.trim() } })
    } catch (failure) {
      setError(errorMessage(failure))
      setSending(false)
    }
  }

  return (
    <div className="card narrow">
      <h1>Criar conta</h1>
      <p className="muted">
        Você vai receber um código por email para ativar a conta. A senha é gerada pelo sistema e mostrada uma única
        vez.
      </p>
      {error !== null && <Alert kind="error">{error}</Alert>}
      <form onSubmit={(event) => void submit(event)}>
        <label>
          Email
          <input type="email" autoComplete="email" required maxLength={254} value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          Nome
          <input type="text" autoComplete="name" required maxLength={100} value={name} onChange={(e) => setName(e.target.value)} />
        </label>
        <label>
          Data de nascimento
          <input type="date" required value={birthDate} onChange={(e) => setBirthDate(e.target.value)} />
        </label>
        <button type="submit" disabled={sending}>
          {sending ? 'Enviando…' : 'Criar conta'}
        </button>
      </form>
      <p className="links">
        <Link to="/login">Já tenho conta</Link>
      </p>
    </div>
  )
}
