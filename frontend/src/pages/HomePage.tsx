import { Link } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { DOCUMENTS, type DocumentGroup } from '../data/documents'
import { useI18n } from '../i18n/useI18n'

const GROUPS: DocumentGroup[] = ['regulation', 'manual', 'api']

/** Public page: what the project is, how to try it and how it works. */
export function HomePage() {
  const { status } = useAuth()
  const { t } = useI18n()
  const home = t.home
  const loggedIn = status === 'authenticated'

  return (
    <div className="home">
      <section className="hero">
        <h1>{home.heading}</h1>
        <p className="lead">{home.lead}</p>
        <div className="actions">
          {loggedIn ? (
            <Link to="/perguntar" className="button">
              {home.askNow}
            </Link>
          ) : (
            <>
              <Link to="/cadastro" className="button">
                {home.signup}
              </Link>
              <Link to="/login" className="button secondary">
                {home.login}
              </Link>
            </>
          )}
        </div>
      </section>

      {!loggedIn && (
        <section className="card">
          <h2>{home.tryHeading}</h2>
          <ol className="steps">
            {home.steps.map((step, index) => (
              <li key={index}>{step}</li>
            ))}
          </ol>
          <p className="muted">{home.api}</p>
        </section>
      )}

      <section className="card">
        <h2>{home.howHeading}</h2>
        <ul className="features">
          {home.features.map((feature, index) => (
            <li key={index}>{feature}</li>
          ))}
        </ul>
      </section>

      <section className="card" id="documentos" aria-labelledby="documentos-titulo">
        <h2 id="documentos-titulo">{home.documentsHeading}</h2>
        <p>{home.documentsLead}</p>
        {GROUPS.map((group) => (
          <div key={group} className="document-group">
            <h3>{home.documentGroups[group]}</h3>
            <ul className="documents">
              {DOCUMENTS.filter((document) => document.group === group).map((document) => (
                <li key={document.code}>
                  <a href={document.url} target="_blank" rel="noopener noreferrer">
                    {document.name}
                  </a>
                  <span className="muted"> — {home.documentDescriptions[document.code]}</span>
                </li>
              ))}
            </ul>
          </div>
        ))}
        <p className="muted not-covered">{home.notCovered}</p>
      </section>

      <section className="card">
        <h2>{home.resultsHeading}</h2>
        <div className="results">
          {home.results.map((result) => (
            <div key={result.value} className="result">
              <span className="result-value">{result.value}</span>
              <span className="result-label">{result.label}</span>
            </div>
          ))}
        </div>
        <p className="muted">{home.methodology}</p>
      </section>

      <section className="card">
        <h2>{home.techHeading}</h2>
        <p>{home.tech}</p>
        <p>
          <a href={home.repository} target="_blank" rel="noreferrer">
            {home.source}
          </a>
        </p>
      </section>
    </div>
  )
}
