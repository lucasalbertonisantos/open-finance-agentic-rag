import { Link, NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { useI18n } from '../i18n/useI18n'
import type { Language } from '../i18n/language'

/** Each language with its name written in itself, as language pickers show them. */
const LANGUAGES: { value: Language; label: string }[] = [
  { value: 'pt', label: 'Português' },
  { value: 'en', label: 'English' },
]

/** Header, page and footer shared by every page. The menu changes with a logged-in user. */
export function Layout() {
  const { status, user, logout } = useAuth()
  const { language, setLanguage, t } = useI18n()
  return (
    <div className="app">
      <header className="header">
        <Link to="/" className="brand">
          Open Finance <span>RAG</span>
        </Link>
        {status === 'authenticated' && user !== null && (
          <nav className="nav" aria-label={t.layout.menu}>
            <NavLink to="/perguntar">{t.layout.ask}</NavLink>
            <NavLink to="/conta">{t.layout.account}</NavLink>
            <span className="user-name">{user.name}</span>
            <button type="button" className="link-button" onClick={() => void logout()}>
              {t.layout.logout}
            </button>
          </nav>
        )}
        {status === 'anonymous' && (
          <nav className="nav" aria-label={t.layout.menu}>
            <NavLink to="/login">{t.layout.login}</NavLink>
            <Link to="/cadastro" className="button small">
              {t.layout.signup}
            </Link>
          </nav>
        )}
        <select
          className="language"
          aria-label={t.layout.language}
          value={language}
          onChange={(e) => setLanguage(e.target.value as Language)}
        >
          {LANGUAGES.map((option) => (
            <option key={option.value} value={option.value} lang={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </header>
      <main className="main">
        <Outlet />
      </main>
      <footer className="footer">
        <p>{t.layout.footer}</p>
        <p className="author">
          {t.layout.developedBy}
          <a href={t.layout.authorSite} target="_blank" rel="noopener noreferrer">
            <img src="/albertoni-logo.svg" alt="Albertoni" width="113" height="19" />
          </a>
        </p>
      </footer>
    </div>
  )
}
