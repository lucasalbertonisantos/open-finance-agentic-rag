import { Link } from 'react-router'
import { useI18n } from '../i18n/useI18n'

export function NotFoundPage() {
  const { t } = useI18n()
  return (
    <div className="card narrow">
      <h1>{t.notFound.heading}</h1>
      <Link to="/">{t.notFound.back}</Link>
    </div>
  )
}
