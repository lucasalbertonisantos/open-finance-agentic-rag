import Markdown from 'react-markdown'
import type { AnswerResponse } from '../api/types'
import { formatNumber } from '../utils/format'
import { Alert } from './Alert'
import { CitationList } from './CitationList'

/**
 * An answer of the assistant: the text in Markdown, the model that answered and the sources.
 * react-markdown does not render raw HTML, so the text of the model cannot inject markup.
 */
export function AnswerView({ answer }: { answer: AnswerResponse }) {
  return (
    <div className="answer">
      <div className="answer-text">
        <Markdown>{answer.answer}</Markdown>
      </div>
      {answer.truncated && (
        <Alert kind="warning">A resposta foi cortada por ser longa demais. Tente uma pergunta mais específica.</Alert>
      )}
      <CitationList citations={answer.citations} />
      <p className="answer-meta">
        {answer.model !== null && <span>Respondido por {answer.model}</span>}
        {answer.usage !== undefined && (
          <span>
            {' · '}
            {formatNumber(answer.usage.inputTokens)} tokens de entrada, {formatNumber(answer.usage.outputTokens)} de
            saída
          </span>
        )}
      </p>
    </div>
  )
}
