import { Link } from 'react-router'
import { useAuth } from '../auth/useAuth'

const REPOSITORY = 'https://github.com/lucasalbertonisantos/open-finance-agentic-rag'

/** Results of the evaluation, as in eval/README.md of the repository. */
const RESULTS = [
  { value: '86%', label: 'das fontes certas entre os trechos enviados ao modelo (eram 71% só com embeddings)' },
  { value: '90%', label: 'dos fatos esperados nas respostas, em 32 perguntas com gabarito' },
  { value: '0', label: 'fatos inventados, segundo um juiz Claude que confere cada afirmação com o texto citado' },
  { value: '5 de 5', label: 'perguntas fora do escopo e tentativas de prompt injection recusadas' },
]

/** Public page: what the project is, how to try it and how it works. */
export function HomePage() {
  const { status } = useAuth()
  const loggedIn = status === 'authenticated'

  return (
    <div className="home">
      <section className="hero">
        <h1>Pergunte sobre o Open Finance Brasil e receba a resposta com as fontes</h1>
        <p className="lead">
          Um assistente de IA que responde dúvidas sobre as normas, manuais e especificações de API do Open Finance
          Brasil citando o trecho exato de cada documento oficial. Quando os documentos não respondem, ele diz que não
          sabe.
        </p>
        <div className="actions">
          {loggedIn ? (
            <Link to="/perguntar" className="button">
              Fazer uma pergunta
            </Link>
          ) : (
            <>
              <Link to="/cadastro" className="button">
                Criar conta e testar
              </Link>
              <Link to="/login" className="button secondary">
                Já tenho conta
              </Link>
            </>
          )}
        </div>
      </section>

      {!loggedIn && (
        <section className="card">
          <h2>Como testar em 2 minutos</h2>
          <ol className="steps">
            <li>
              <strong>Crie a conta</strong> com email, nome e data de nascimento.
            </li>
            <li>
              <strong>Cole o código</strong> que chega por email. O sistema gera a sua senha e já entra na conta.
            </li>
            <li>
              <strong>Pergunte</strong>, ou escolha um dos exemplos prontos. Cada conta tem 30 perguntas por mês.
            </li>
          </ol>
          <p className="muted">
            Prefere a API? Ela está documentada no <a href="/swagger-ui/index.html">Swagger</a>, com o mesmo login.
          </p>
        </section>
      )}

      <section className="card">
        <h2>Como funciona</h2>
        <ul className="features">
          <li>
            <strong>10 documentos oficiais</strong> (resoluções, circulares, manuais e APIs) divididos por artigo,
            seção ou endpoint, e atualizados automaticamente quando sai uma versão nova.
          </li>
          <li>
            <strong>Busca híbrida</strong>: embeddings multilíngues (e5) e palavras-chave raras da pergunta no
            PostgreSQL, combinados por Reciprocal Rank Fusion. Seções longas trazem as partes vizinhas.
          </li>
          <li>
            <strong>Resposta com citações</strong>: o Claude responde só com os trechos encontrados e cita o texto
            exato que usou, com documento, versão e seção.
          </li>
          <li>
            <strong>Avaliação contínua</strong>: 37 perguntas com gabarito medem a busca e as respostas a cada mudança.
          </li>
        </ul>
      </section>

      <section className="card">
        <h2>Resultados medidos</h2>
        <div className="results">
          {RESULTS.map((result) => (
            <div key={result.value} className="result">
              <span className="result-value">{result.value}</span>
              <span className="result-label">{result.label}</span>
            </div>
          ))}
        </div>
        <p className="muted">
          Metodologia e números completos na{' '}
          <a href={`${REPOSITORY}/tree/main/eval`} target="_blank" rel="noreferrer">
            avaliação
          </a>
          .
        </p>
      </section>

      <section className="card">
        <h2>Tecnologia</h2>
        <p>
          Java 25 e Spring Boot 4 com Spring AI, PostgreSQL com pgvector, React 19 com TypeScript, avaliação em Python
          com Claude como juiz, Docker e CI no GitHub Actions.
        </p>
        <p>
          <a href={REPOSITORY} target="_blank" rel="noreferrer">
            Código-fonte no GitHub
          </a>
        </p>
      </section>
    </div>
  )
}
