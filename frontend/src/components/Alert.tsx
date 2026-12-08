import type { ReactNode } from 'react'

interface AlertProps {
  kind?: 'error' | 'info' | 'warning'
  children: ReactNode
}

/** A message in a colored box; errors are announced by screen readers. */
export function Alert({ kind = 'info', children }: AlertProps) {
  return (
    <div className={`alert alert-${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      {children}
    </div>
  )
}
