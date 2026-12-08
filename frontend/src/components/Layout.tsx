import { Link, NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/useAuth'

/** Header, page and footer shared by every page. The menu changes with a logged-in user. */
export function Layout() {
  const { status, user, logout } = useAuth()
  return (
    <div className="app">
      <header className="header">
        <Link to="/" className="brand">
          Open Finance <span>RAG</span>
        </Link>
        {status === 'authenticated' && user !== null && (
          <nav className="nav" aria-label="Menu principal">
            <NavLink to="/perguntar">Perguntar</NavLink>
            <NavLink to="/conta">Minha conta</NavLink>
            <span className="user-name">{user.name}</span>
            <button type="button" className="link-button" onClick={() => void logout()}>
              Sair
            </button>
          </nav>
        )}
        {status === 'anonymous' && (
          <nav className="nav" aria-label="Menu principal">
            <NavLink to="/login">Entrar</NavLink>
            <Link to="/cadastro" className="button small">
              Criar conta
            </Link>
          </nav>
        )}
      </header>
      <main className="main">
        <Outlet />
      </main>
      <footer className="footer">
        Projeto pessoal de estudo. Não é afiliado ao Open Finance Brasil nem ao Banco Central do Brasil. As respostas
        são geradas por IA e podem conter erros: confira sempre os trechos citados.
      </footer>
    </div>
  )
}
