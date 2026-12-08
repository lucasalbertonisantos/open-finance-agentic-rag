import { useEffect, useState } from 'react'
import { usersApi } from '../api/endpoints'
import type { Usage } from '../api/types'
import { useAuth } from '../auth/useAuth'
import { Alert } from '../components/Alert'
import { useI18n } from '../i18n/useI18n'
import { errorMessage } from '../utils/errorMessages'
import { formatDate } from '../utils/format'

export function AccountPage() {
  const { user, isAdmin } = useAuth()
  const { language, t } = useI18n()
  const [usage, setUsage] = useState<Usage | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    usersApi
      .usage()
      .then(setUsage)
      .catch((failure: unknown) => setError(failure))
  }, [])

  if (user === null) {
    return null
  }
  return (
    <div className="card">
      <h1>{t.account.heading}</h1>
      <dl className="details">
        <dt>{t.account.name}</dt>
        <dd>{user.name}</dd>
        <dt>{t.account.email}</dt>
        <dd>{user.email}</dd>
        <dt>{t.account.birthDate}</dt>
        <dd>{formatDate(user.birthDate, language)}</dd>
        <dt>{t.account.role}</dt>
        <dd>{isAdmin ? t.account.admin : t.account.user}</dd>
        <dt>{t.account.registeredAt}</dt>
        <dd>{formatDate(user.registeredAt, language)}</dd>
      </dl>

      <h2>{t.account.usageHeading}</h2>
      {error !== null && <Alert kind="error">{errorMessage(error, t)}</Alert>}
      {usage !== null && (
        <>
          {isAdmin && <p className="muted">{t.account.adminNoLimit}</p>}
          <UsageBar label={t.account.questions} used={usage.queries} limit={usage.queryLimit} />
          <UsageBar label={t.account.otherCalls} used={usage.otherCalls} limit={usage.otherLimit} />
          <p className="muted">{t.account.renewsOn(formatDate(usage.renewsOn, language))}</p>
        </>
      )}
    </div>
  )
}

function UsageBar({ label, used, limit }: { label: string; used: number; limit: number }) {
  const { t } = useI18n()
  return (
    <div className="usage">
      <span>{t.account.usage(label, used, limit)}</span>
      <progress value={Math.min(used, limit)} max={limit} aria-label={label} />
    </div>
  )
}
