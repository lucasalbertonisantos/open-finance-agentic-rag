import Markdown from 'react-markdown'
import type { AnswerResponse } from '../api/types'
import { useI18n } from '../i18n/useI18n'
import { formatNumber } from '../utils/format'
import { Alert } from './Alert'
import { CitationList } from './CitationList'

/**
 * An answer of the assistant: the text in Markdown, the model that answered and the sources.
 * react-markdown does not render raw HTML, so the text of the model cannot inject markup.
 */
export function AnswerView({ answer }: { answer: AnswerResponse }) {
  const { language, t } = useI18n()
  return (
    <div className="answer">
      <div className="answer-text">
        <Markdown>{answer.answer}</Markdown>
      </div>
      {answer.truncated && <Alert kind="warning">{t.answer.truncated}</Alert>}
      <CitationList citations={answer.citations} />
      <p className="answer-meta">
        {answer.model !== null && <span>{t.answer.model(answer.model)}</span>}
        {answer.usage !== undefined && (
          <span>
            {' · '}
            {t.answer.tokens(
              formatNumber(answer.usage.inputTokens, language),
              formatNumber(answer.usage.outputTokens, language),
            )}
          </span>
        )}
      </p>
    </div>
  )
}
