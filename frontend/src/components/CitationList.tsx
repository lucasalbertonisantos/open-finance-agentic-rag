import type { Citation } from '../api/types'
import { joinLines } from '../utils/format'

/** The passages of the documents that support an answer, with the cited text on demand. */
export function CitationList({ citations }: { citations: Citation[] }) {
  if (citations.length === 0) {
    return null
  }
  return (
    <section className="citations" aria-label="Fontes">
      <h3>Fontes ({citations.length})</h3>
      <ol>
        {citations.map((citation, index) => (
          <li key={index}>
            <details>
              <summary>
                <strong>{citation.documentName}</strong> <span className="muted">({citation.version})</span>
                {' · '}
                {citation.section}
              </summary>
              <blockquote>{joinLines(citation.citedText)}</blockquote>
            </details>
          </li>
        ))}
      </ol>
    </section>
  )
}
