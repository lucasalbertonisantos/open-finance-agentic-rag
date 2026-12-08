import { useEffect, useState, type FormEvent, type KeyboardEvent } from 'react'
import { questionsApi, usersApi } from '../api/endpoints'
import type { AnswerResponse, Usage } from '../api/types'
import { useAuth } from '../auth/useAuth'
import { Alert } from '../components/Alert'
import { AnswerView } from '../components/AnswerView'
import { errorMessage } from '../utils/errorMessages'
import { formatDate } from '../utils/format'

const MAX_LENGTH = 2000

/** Models an administrator can choose; empty lets the backend choose by the monthly tiers. */
const MODELS = [
  { value: '', label: 'Automático' },
  { value: 'claude-opus-5-5', label: 'Claude Opus 5.5' },
  { value: 'claude-sonnet-5-5', label: 'Claude Sonnet 5.5' },
  { value: 'claude-haiku-5-5', label: 'Claude Haiku 5.5' },
]

const EXAMPLES = [
  'Qual o prazo de validade de um consentimento?',
  'Qual o status de um consentimento logo após ser criado e o que acontece se o cliente não confirmar?',
  'Quais são os limites mínimos de transações por minuto que as instituições devem suportar?',
  'Como obter o saldo de uma conta pela API?',
  'Existe ambiente de teste para fazer a integração com o Open Finance?',
]

interface Exchange {
  question: string
  answer: AnswerResponse
}

export function AskPage() {
  const { isAdmin } = useAuth()
  const [question, setQuestion] = useState('')
  const [model, setModel] = useState('')
  const [history, setHistory] = useState<Exchange[]>([])
  const [usage, setUsage] = useState<Usage | null>(null)
  const [error, setError] = useState<string | null>(null)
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
      setError(errorMessage(failure))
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
        <label htmlFor="question">Sua pergunta sobre o Open Finance Brasil</label>
        <textarea
          id="question"
          rows={4}
          maxLength={MAX_LENGTH}
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          onKeyDown={sendWithCtrlEnter}
          placeholder="Ex.: Qual o prazo de validade de um consentimento?"
        />
        <div className="ask-actions">
          <span className="muted">
            {question.length}/{MAX_LENGTH} · Ctrl+Enter envia
          </span>
          {isAdmin && (
            <label className="inline">
              Modelo
              <select value={model} onChange={(e) => setModel(e.target.value)}>
                {MODELS.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            </label>
          )}
          <button type="submit" disabled={asking || question.trim().length === 0}>
            {asking ? 'Pesquisando nos documentos…' : 'Perguntar'}
          </button>
        </div>
        {usage !== null && !isAdmin && (
          <p className="muted usage-line">
            Perguntas neste mês: {usage.queries} de {usage.queryLimit} · renova em {formatDate(usage.renewsOn)}
          </p>
        )}
      </form>

      {error !== null && <Alert kind="error">{error}</Alert>}

      {history.length === 0 && !asking && (
        <div className="examples">
          <p className="muted">Experimente:</p>
          {EXAMPLES.map((example) => (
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
