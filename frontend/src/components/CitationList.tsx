import type { Citation } from '../api/types'
import { useI18n } from '../i18n/useI18n'
import { joinLines } from '../utils/format'

/** A passage of a document with every text the answer quoted from it. */
interface Source {
  key: string
  documentName: string
  version: string
  section: string
  quotes: string[]
}

/**
 * Groups the citations by passage: the model cites each quoted sentence apart, so one passage
 * can come several times. Each passage appears once, in the order of its first citation, with
 * its quotes without repeats.
 */
function groupBySource(citations: Citation[]): Source[] {
  const sources = new Map<string, Source>()
  for (const citation of citations) {
    const key = [citation.document, citation.version, citation.section].join('\u0000')
    const source = sources.get(key) ?? {
      key,
      documentName: citation.documentName,
      version: citation.version,
      section: citation.section,
      quotes: [],
    }
    const quote = joinLines(citation.citedText)
    if (!source.quotes.includes(quote)) {
      source.quotes.push(quote)
    }
    sources.set(key, source)
  }
  return [...sources.values()]
}

/** The passages of the documents that support an answer, with the cited text on demand. */
export function CitationList({ citations }: { citations: Citation[] }) {
  const { t } = useI18n()
  if (citations.length === 0) {
    return null
  }
  const sources = groupBySource(citations)
  return (
    <section className="citations" aria-label={t.answer.sources}>
      <h3>
        {t.answer.sources} ({sources.length})
      </h3>
      <ol>
        {sources.map((source) => (
          <li key={source.key}>
            <details>
              <summary>
                <strong>{source.documentName}</strong> <span className="muted">({source.version})</span>
                {' · '}
                {source.section}
              </summary>
              {source.quotes.map((quote) => (
                <blockquote key={quote}>{quote}</blockquote>
              ))}
            </details>
          </li>
        ))}
      </ol>
    </section>
  )
}
