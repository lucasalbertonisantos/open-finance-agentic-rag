import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { App } from '../App'
import { AuthProvider } from '../auth/AuthProvider'
import { startSession } from '../auth/session'
import { tokens } from './fakeApi'

/** Renders the whole interface at a route, optionally with a logged-in session. */
export function renderApp(route = '/', options: { loggedIn?: boolean } = {}) {
  if (options.loggedIn) {
    startSession(tokens(1))
  }
  return render(
    <MemoryRouter initialEntries={[route]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  )
}
