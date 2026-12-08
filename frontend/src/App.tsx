import { Route, Routes } from 'react-router'
import { RequireAuth } from './auth/RequireAuth'
import { Layout } from './components/Layout'
import { AccountPage } from './pages/AccountPage'
import { ActivatePage } from './pages/ActivatePage'
import { AskPage } from './pages/AskPage'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { PasswordResetPage } from './pages/PasswordResetPage'
import { SignupPage } from './pages/SignupPage'

/** Routes of the interface. The router and the session provider come from main.tsx (or the tests). */
export function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<HomePage />} />
        <Route
          path="perguntar"
          element={
            <RequireAuth>
              <AskPage />
            </RequireAuth>
          }
        />
        <Route
          path="conta"
          element={
            <RequireAuth>
              <AccountPage />
            </RequireAuth>
          }
        />
        <Route path="login" element={<LoginPage />} />
        <Route path="cadastro" element={<SignupPage />} />
        <Route path="ativar" element={<ActivatePage />} />
        <Route path="nova-senha" element={<PasswordResetPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
