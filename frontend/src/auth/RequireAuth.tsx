import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useI18n } from '../i18n/useI18n'
import { useAuth } from './useAuth'

/** Shows the page only to a logged-in user; others go to the login and come back after it. */
export function RequireAuth({ children }: { children: ReactNode }) {
  const { status } = useAuth()
  const { t } = useI18n()
  const location = useLocation()
  if (status === 'loading') {
    return <p className="loading">{t.loading}</p>
  }
  if (status === 'anonymous') {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return children
}
