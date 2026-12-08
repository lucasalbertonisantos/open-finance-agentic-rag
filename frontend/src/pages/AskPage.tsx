import { useEffect, useState, type FormEvent, type KeyboardEvent } from 'react'
import { questionsApi, usersApi } from '../api/endpoints'
import type { AnswerResponse, Usage } from '../api/types'
import { useAuth } from '../auth/useAuth'
import { Alert } from '../components/Alert'
import { AnswerView } from '../components/AnswerView'
import { useI18n } from '../i18n/useI18n'
import { errorMessage } from '../utils/errorMessages'
import { formatDate } from '../utils/format'

const MAX_LENGTH = 2000

/** Models an administrator can choose; the automatic option lets the backend choose by the monthly tiers. */
const MODELS = [
  { value: 'claude-opus-5-5', label: 'Claude Opus 5.5' },
  { value: 'claude-sonnet-5-5', label: 'Claude Sonnet 5.5' },
  { value: 'claude-haiku-5-5', label: 'Claude Haiku 5.5' },
]

interface Exchange {
  question: string
  answer: AnswerResponse
}

export function AskPage() {
  const { isAdmin } = useAuth()
  const { language, t } = useI18n()
  const [question, setQuestion] = useState('')
  const [model, setModel] = useState('')
  const [history, setHistory] = useState<Exchange[]>([])
  const [usage, setUsage] = useState<Usage | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [asking, setAsking] = useState(false)

  useEffect(() => {
    // The usage is read once; each answer then counts locally, to spare the monthly API calls.
    usersApi
      .usage()
      .then(setUsage)
      .catch(() => setUsage(null))
  }, [])

  async function ask() {
    const text = question.trim()
    if (text.length === 0 || asking) {
      return
    }
    setError(null)
    setAsking(true)
    try {
      const answer = await questionsApi.ask(text, isAdmin ? model : undefined)
      setHistory((previous) => [{ question: text, answer }, ...previous])
      setQuestion('')
      setUsage((previous) => (previous === null ? null : { ...previous, queries: previous.queries + 1 }))
    } catch (failure) {
      setError(failure)
    } finally {
      setAsking(false)
    }
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    void ask()
  }

  function sendWithCtrlEnter(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) {
      event.preventDefault()
      void ask()
    }
  }

  return (
    <div className="ask">
      <form className="card" onSubmit={submit}>
        <label htmlFor="question">{t.ask.label}</label>
        <textarea
          id="question"
          rows={4}
          maxLength={MAX_LENGTH}
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          onKeyDown={sendWithCtrlEnter}
          placeholder={t.ask.placeholder}
        />
        <div className="ask-actions">
          <span className="muted">{t.ask.counter(question.length, MAX_LENGTH)}</span>
          {isAdmin && (
            <label className="inline">
              {t.ask.model}
              <select value={model} onChange={(e) => setModel(e.target.value)}>
                <option value="">{t.ask.automatic}</option>
                {MODELS.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            </label>
          )}
          <button type="submit" disabled={asking || question.trim().length === 0}>
            {asking ? t.ask.asking : t.ask.submit}
          </button>
        </div>
        {usage !== null && !isAdmin && (
          <p className="muted usage-line">
            {t.ask.usage(usage.queries, usage.queryLimit, formatDate(usage.renewsOn, language))}
          </p>
        )}
      </form>

      {error !== null && <Alert kind="error">{errorMessage(error, t)}</Alert>}

      {history.length === 0 && !asking && (
        <div className="examples">
          {t.ask.note !== null && <p className="muted">{t.ask.note}</p>}
          <p className="muted">{t.ask.examplesHeading}</p>
          {t.ask.examples.map((example) => (
            <button key={example} type="button" className="chip" onClick={() => setQuestion(example)}>
              {example}
            </button>
          ))}
        </div>
      )}

      {history.map((exchange, index) => (
        <article key={history.length - index} className="card exchange">
          <h2 className="question">{exchange.question}</h2>
          <AnswerView answer={exchange.answer} />
        </article>
      ))}
    </div>
  )
}
