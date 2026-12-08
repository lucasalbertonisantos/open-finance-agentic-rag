import { useEffect, useState } from 'react'
import { usersApi } from '../api/endpoints'
import type { Usage } from '../api/types'
import { useAuth } from '../auth/useAuth'
import { Alert } from '../components/Alert'
import { errorMessage } from '../utils/errorMessages'
import { formatDate } from '../utils/format'

export function AccountPage() {
  const { user, isAdmin } = useAuth()
  const [usage, setUsage] = useState<Usage | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    usersApi
      .usage()
      .then(setUsage)
      .catch((failure: unknown) => setError(errorMessage(failure)))
  }, [])

  if (user === null) {
    return null
  }
  return (
    <div className="card">
      <h1>Minha conta</h1>
      <dl className="details">
        <dt>Nome</dt>
        <dd>{user.name}</dd>
        <dt>Email</dt>
        <dd>{user.email}</dd>
        <dt>Data de nascimento</dt>
        <dd>{formatDate(user.birthDate)}</dd>
        <dt>Perfil</dt>
        <dd>{isAdmin ? 'Administrador' : 'Usuário'}</dd>
        <dt>Cadastro</dt>
        <dd>{formatDate(user.registeredAt)}</dd>
      </dl>

      <h2>Uso neste mês</h2>
      {error !== null && <Alert kind="error">{error}</Alert>}
      {usage !== null && (
        <>
          {isAdmin && <p className="muted">Administradores não têm limite individual.</p>}
          <UsageBar label="Perguntas" used={usage.queries} limit={usage.queryLimit} />
          <UsageBar label="Outras chamadas à API" used={usage.otherCalls} limit={usage.otherLimit} />
          <p className="muted">Os limites renovam em {formatDate(usage.renewsOn)}.</p>
        </>
      )}
    </div>
  )
}

function UsageBar({ label, used, limit }: { label: string; used: number; limit: number }) {
  return (
    <div className="usage">
      <span>
        {label}: {used} de {limit}
      </span>
      <progress value={Math.min(used, limit)} max={limit} aria-label={label} />
    </div>
  )
}
