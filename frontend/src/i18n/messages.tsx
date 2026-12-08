import type { ReactNode } from 'react'
import type { DocumentGroup } from '../data/documents'

const REPOSITORY = 'https://github.com/lucasalbertonisantos/open-finance-agentic-rag'

/**
 * Texts of the interface in Portuguese. It defines the shape of the messages: the English
 * version has the same keys, and the compiler points out a missing one.
 */
const pt = {
  title: 'Open Finance RAG — respostas com fontes',
  layout: {
    menu: 'Menu principal',
    ask: 'Perguntar',
    account: 'Minha conta',
    logout: 'Sair',
    login: 'Entrar',
    signup: 'Criar conta',
    language: 'Idioma',
    developedBy: 'Desenvolvido por',
    authorSite: 'https://albertoni.com.br/pt-br/',
    footer:
      'Projeto pessoal de estudo. Não é afiliado ao Open Finance Brasil nem ao Banco Central do Brasil. As respostas são geradas por IA e podem conter erros: confira sempre os trechos citados.',
  },
  loading: 'Carregando…',
  errors: {
    codes: {
      INVALID_CREDENTIALS: 'Email ou senha incorretos.',
      INVALID_TOKEN: 'Código inválido ou expirado. Peça um novo código.',
      INVALID_REQUEST: 'Verifique os campos preenchidos.',
      INVALID_USER_DATA: 'Dados inválidos. É preciso ter 18 anos ou mais para criar a conta.',
      EMAIL_UNAVAILABLE: 'Não foi possível enviar o email agora. Tente novamente em alguns minutos.',
      TOO_MANY_REQUESTS: 'Muitas tentativas seguidas. Aguarde um pouco e tente de novo.',
      USAGE_LIMIT_EXCEEDED: 'Você atingiu o limite do mês. Os limites renovam no dia 1º.',
      SERVICE_LIMIT_REACHED: 'O serviço atingiu o limite de perguntas deste mês. Tente novamente no próximo mês.',
      MODEL_UNAVAILABLE: 'O modelo de IA está indisponível agora. Tente novamente em instantes.',
      ANSWER_REFUSED: 'O modelo se recusou a responder esta pergunta.',
      MODEL_CHOICE_FORBIDDEN: 'Somente administradores podem escolher o modelo.',
      UNSUPPORTED_MODEL: 'Modelo não suportado.',
      SESSION_EXPIRED: 'Sua sessão expirou. Entre novamente.',
      NETWORK_ERROR: 'Não foi possível conectar ao servidor. Verifique sua internet.',
    } as Record<string, string>,
    fallback: 'Algo deu errado. Tente novamente.',
  },
  home: {
    heading: 'Pergunte sobre o Open Finance Brasil e receba a resposta com as fontes',
    lead: 'Um assistente de IA que responde dúvidas sobre as normas, manuais e especificações de API do Open Finance Brasil citando o trecho exato de cada documento oficial. Quando os documentos não respondem, ele diz que não sabe.',
    askNow: 'Fazer uma pergunta',
    signup: 'Criar conta e testar',
    login: 'Já tenho conta',
    tryHeading: 'Como testar em 2 minutos',
    steps: [
      <>
        <strong>Crie a conta</strong> com email, nome e data de nascimento.
      </>,
      <>
        <strong>Cole o código</strong> que chega por email. O sistema gera a sua senha e já entra na conta.
      </>,
      <>
        <strong>Pergunte</strong>, ou escolha um dos exemplos prontos. Cada conta tem 30 perguntas por mês.
      </>,
    ] as ReactNode[],
    api: (
      <>
        Prefere a API? Ela está documentada no <a href="/swagger-ui/index.html">Swagger</a>, com o mesmo login.
      </>
    ) as ReactNode,
    howHeading: 'Como funciona',
    features: [
      <>
        <a href="#documentos">
          <strong>10 documentos oficiais</strong>
        </a>{' '}
        (resoluções, circulares, manuais e APIs) divididos por artigo, seção
        ou endpoint, e atualizados automaticamente quando sai uma versão nova.
      </>,
      <>
        <strong>Busca híbrida</strong>: embeddings multilíngues (e5) e palavras-chave raras da pergunta no
        PostgreSQL, combinados por Reciprocal Rank Fusion. Seções longas trazem as partes vizinhas.
      </>,
      <>
        <strong>Resposta com citações</strong>: o Claude responde só com os trechos encontrados e cita o texto exato
        que usou, com documento, versão e seção.
      </>,
      <>
        <strong>Avaliação contínua</strong>: 37 perguntas com gabarito medem a busca e as respostas a cada mudança.
      </>,
    ] as ReactNode[],
    documentsHeading: 'Documentos usados',
    documentsLead:
      'O assistente responde somente com estes 10 documentos. Eles são baixados das fontes oficiais e indexados de novo quando sai uma versão nova; cada fonte citada mostra a versão usada.',
    documentGroups: {
      regulation: 'Normas',
      manual: 'Manuais (Instruções Normativas BCB)',
      api: 'Especificações de API (OpenAPI)',
    } as Record<DocumentGroup, string>,
    documentDescriptions: {
      RES_CONJ_1: 'Regulamentação base: objetivos, participantes, escopo, consentimento e responsabilidades.',
      CIRC_4015: 'Escopo dos dados e serviços compartilhados.',
      RES_BCB_32: 'Requisitos técnicos e procedimentos operacionais para implementar o Open Finance.',
      MANUAL_APIS: 'Regras das APIs do Open Finance.',
      MANUAL_SECURITY: 'Requisitos de segurança.',
      MANUAL_SCOPE: 'Detalhe dos dados e serviços que podem ser compartilhados.',
      MANUAL_CX: 'Regras da jornada do cliente.',
      API_CONSENTS: 'Criação, consulta, renovação e revogação de consentimentos.',
      API_ACCOUNTS: 'Contas: saldos, limites e transações.',
      API_RESOURCES: 'Recursos vinculados a um consentimento.',
    } as Record<string, string>,
    notCovered:
      'Ficam de fora, por enquanto, as outras APIs (como pagamentos, cartões de crédito, empréstimos e investimentos), as outras normas e a documentação do portal do desenvolvedor do Open Finance Brasil. Perguntas sobre esses assuntos recebem a resposta de que os documentos não tratam deles.',
    resultsHeading: 'Resultados medidos',
    results: [
      { value: '86%', label: 'das fontes certas entre os trechos enviados ao modelo (eram 71% só com embeddings)' },
      { value: '90%', label: 'dos fatos esperados nas respostas, em 32 perguntas com gabarito' },
      { value: '0', label: 'fatos inventados, segundo um juiz Claude que confere cada afirmação com o texto citado' },
      { value: '5 de 5', label: 'perguntas fora do escopo e tentativas de prompt injection recusadas' },
    ],
    methodology: (
      <>
        Metodologia e números completos na{' '}
        <a href={`${REPOSITORY}/tree/main/eval`} target="_blank" rel="noreferrer">
          avaliação
        </a>
        .
      </>
    ) as ReactNode,
    techHeading: 'Tecnologia',
    tech: 'Java 25 e Spring Boot 4 com Spring AI, PostgreSQL com pgvector, React 19 com TypeScript, avaliação em Python com Claude como juiz, Docker e CI no GitHub Actions.',
    source: 'Código-fonte no GitHub',
    repository: REPOSITORY,
  },
  ask: {
    label: 'Sua pergunta sobre o Open Finance Brasil',
    placeholder: 'Ex.: Qual o prazo de validade de um consentimento?',
    counter: (length: number, max: number) => `${length}/${max} · Ctrl+Enter envia`,
    model: 'Modelo',
    automatic: 'Automático',
    submit: 'Perguntar',
    asking: 'Pesquisando nos documentos…',
    usage: (used: number, limit: number, renewsOn: string) =>
      `Perguntas neste mês: ${used} de ${limit} · renova em ${renewsOn}`,
    examplesHeading: 'Experimente:',
    examples: [
      'Qual o prazo de validade de um consentimento?',
      'Qual o status de um consentimento logo após ser criado e o que acontece se o cliente não confirmar?',
      'Quais são os limites mínimos de transações por minuto que as instituições devem suportar?',
      'Como obter o saldo de uma conta pela API?',
      'Existe ambiente de teste para fazer a integração com o Open Finance?',
    ],
    note: null as string | null,
  },
  answer: {
    truncated: 'A resposta foi cortada por ser longa demais. Tente uma pergunta mais específica.',
    model: (model: string) => `Respondido por ${model}`,
    tokens: (input: string, output: string) => `${input} tokens de entrada, ${output} de saída`,
    sources: 'Fontes',
  },
  password: {
    warning: (
      <>
        Esta é a sua senha. Ela aparece <strong>só agora</strong>: guarde em um gerenciador de senhas antes de sair
        desta página.
      </>
    ) as ReactNode,
    copy: 'Copiar',
    copied: 'Copiada',
    enter: 'Entrar e fazer uma pergunta',
    entering: 'Entrando…',
    goToLogin: 'Ir para o login',
  },
  login: {
    heading: 'Entrar',
    lead: 'Tire dúvidas sobre as normas, manuais e APIs do Open Finance Brasil.',
    expired: 'Sua sessão expirou. Entre novamente.',
    email: 'Email',
    password: 'Senha',
    submit: 'Entrar',
    sending: 'Entrando…',
    signup: 'Criar conta',
    activation: 'Tenho um código de ativação',
    forgot: 'Esqueci a senha',
  },
  signup: {
    heading: 'Criar conta',
    lead: 'Você vai receber um código por email para ativar a conta. A senha é gerada pelo sistema e mostrada uma única vez.',
    email: 'Email',
    name: 'Nome',
    birthDate: 'Data de nascimento',
    submit: 'Criar conta',
    sending: 'Enviando…',
    login: 'Já tenho conta',
  },
  activate: {
    heading: 'Ativar conta',
    done: 'Conta ativada',
    sent: (email: string): ReactNode => (
      <>
        Enviamos um código para <strong>{email}</strong>. Ele vale por 30 minutos. Confira também a caixa de spam.
      </>
    ),
    code: 'Código recebido por email',
    email: 'Email da conta (opcional, para entrar em seguida)',
    submit: 'Ativar',
    sending: 'Ativando…',
    resend: 'Não recebi: pedir novo código',
  },
  reset: {
    heading: 'Esqueci a senha',
    done: 'Nova senha',
    lead: 'Enviaremos um código para o seu email. A senha atual continua valendo até você confirmar.',
    email: 'Email',
    submit: 'Enviar código',
    sending: 'Enviando…',
    haveCode: 'Já tenho um código',
    sent: 'Se o email tiver uma conta, você vai receber um código em instantes.',
    code: 'Código recebido por email',
    confirm: 'Gerar nova senha',
    confirming: 'Confirmando…',
    back: 'Voltar ao login',
  },
  account: {
    heading: 'Minha conta',
    name: 'Nome',
    email: 'Email',
    birthDate: 'Data de nascimento',
    role: 'Perfil',
    admin: 'Administrador',
    user: 'Usuário',
    registeredAt: 'Cadastro',
    usageHeading: 'Uso neste mês',
    adminNoLimit: 'Administradores não têm limite individual.',
    questions: 'Perguntas',
    otherCalls: 'Outras chamadas à API',
    usage: (label: string, used: number, limit: number) => `${label}: ${used} de ${limit}`,
    renewsOn: (date: string) => `Os limites renovam em ${date}.`,
  },
  notFound: {
    heading: 'Página não encontrada',
    back: 'Voltar ao início',
  },
}

/** Shape of the texts of the interface. */
export type Messages = typeof pt

/** Texts of the interface in English. */
const en: Messages = {
  title: 'Open Finance RAG — answers with sources',
  layout: {
    menu: 'Main menu',
    ask: 'Ask',
    account: 'My account',
    logout: 'Log out',
    login: 'Log in',
    signup: 'Sign up',
    language: 'Language',
    developedBy: 'Developed by',
    authorSite: 'https://albertoni.com.br/en/',
    footer:
      'Personal study project. Not affiliated with Open Finance Brasil or the Central Bank of Brazil. The answers are generated by AI and may contain mistakes: always check the cited passages.',
  },
  loading: 'Loading…',
  errors: {
    codes: {
      INVALID_CREDENTIALS: 'Wrong email or password.',
      INVALID_TOKEN: 'Invalid or expired code. Ask for a new one.',
      INVALID_REQUEST: 'Check the fields you filled in.',
      INVALID_USER_DATA: 'Invalid data. You must be 18 or older to sign up.',
      EMAIL_UNAVAILABLE: 'The email could not be sent now. Try again in a few minutes.',
      TOO_MANY_REQUESTS: 'Too many attempts in a row. Wait a little and try again.',
      USAGE_LIMIT_EXCEEDED: 'You reached the limit of the month. The limits renew on the 1st.',
      SERVICE_LIMIT_REACHED: 'The service reached its limit of questions this month. Try again next month.',
      MODEL_UNAVAILABLE: 'The AI model is unavailable now. Try again in a moment.',
      ANSWER_REFUSED: 'The model refused to answer this question.',
      MODEL_CHOICE_FORBIDDEN: 'Only administrators can choose the model.',
      UNSUPPORTED_MODEL: 'Unsupported model.',
      SESSION_EXPIRED: 'Your session expired. Log in again.',
      NETWORK_ERROR: 'Could not reach the server. Check your connection.',
    },
    fallback: 'Something went wrong. Try again.',
  },
  home: {
    heading: 'Ask about Open Finance Brasil and get the answer with its sources',
    lead: 'An AI assistant that answers questions about the rules, manuals and API specifications of Open Finance Brasil, the Brazilian open banking, quoting the exact passage of each official document. When the documents do not answer, it says it does not know.',
    askNow: 'Ask a question',
    signup: 'Sign up and try it',
    login: 'I have an account',
    tryHeading: 'Try it in 2 minutes',
    steps: [
      <>
        <strong>Sign up</strong> with your email, name and date of birth.
      </>,
      <>
        <strong>Paste the code</strong> sent by email. The system generates your password and logs you in.
      </>,
      <>
        <strong>Ask</strong>, or pick one of the examples. Each account has 30 questions a month.
      </>,
    ],
    api: (
      <>
        Prefer the API? It is documented in <a href="/swagger-ui/index.html">Swagger</a>, with the same login.
      </>
    ),
    howHeading: 'How it works',
    features: [
      <>
        <a href="#documentos">
          <strong>10 official documents</strong>
        </a>{' '}
        (resolutions, circulars, manuals and APIs), in Portuguese, split by
        article, section or endpoint, and updated automatically when a new version comes out.
      </>,
      <>
        <strong>Hybrid search</strong>: multilingual embeddings (e5) and the rare keywords of the question in
        PostgreSQL, combined by Reciprocal Rank Fusion. Long sections bring their neighbor parts.
      </>,
      <>
        <strong>Answers with citations</strong>: Claude answers only from the passages found and quotes the exact
        text it used, with document, version and section. Ask in English and the answer comes in English.
      </>,
      <>
        <strong>Continuous evaluation</strong>: 37 questions with expected answers measure the search and the answers
        at every change.
      </>,
    ],
    documentsHeading: 'Documents used',
    documentsLead:
      'The assistant answers only from these 10 documents, in Portuguese. They are downloaded from the official sources and indexed again when a new version comes out; each cited source shows the version used.',
    documentGroups: {
      regulation: 'Regulations',
      manual: 'Manuals (Central Bank normative instructions)',
      api: 'API specifications (OpenAPI)',
    },
    documentDescriptions: {
      RES_CONJ_1: 'Base regulation: objectives, participants, scope, consent and responsibilities.',
      CIRC_4015: 'Scope of the data and services shared.',
      RES_BCB_32: 'Technical requirements and operational procedures to implement Open Finance.',
      MANUAL_APIS: 'Rules of the Open Finance APIs.',
      MANUAL_SECURITY: 'Security requirements.',
      MANUAL_SCOPE: 'Detail of the data and services that can be shared.',
      MANUAL_CX: 'Rules of the customer journey.',
      API_CONSENTS: 'Creation, reading, renewal and revocation of consents.',
      API_ACCOUNTS: 'Accounts: balances, limits and transactions.',
      API_RESOURCES: 'Resources linked to a consent.',
    },
    notCovered:
      'Not covered for now: the other APIs (such as payments, credit cards, loans and investments), the other regulations and the developer portal documentation of Open Finance Brasil. Questions about them get the answer that the documents do not cover the subject.',
    resultsHeading: 'Measured results',
    results: [
      { value: '86%', label: 'of the right sources among the passages sent to the model (71% with embeddings only)' },
      { value: '90%', label: 'of the expected facts in the answers, over 32 questions with expected answers' },
      { value: '0', label: 'invented facts, according to a Claude judge that checks every claim against the cited text' },
      { value: '5 of 5', label: 'out-of-scope questions and prompt injection attempts declined' },
    ],
    methodology: (
      <>
        Methodology and full numbers in the{' '}
        <a href={`${REPOSITORY}/tree/main/eval`} target="_blank" rel="noreferrer">
          evaluation
        </a>{' '}
        (questions in Portuguese).
      </>
    ),
    techHeading: 'Technology',
    tech: 'Java 25 and Spring Boot 4 with Spring AI, PostgreSQL with pgvector, React 19 with TypeScript, evaluation in Python with Claude as the judge, Docker and CI on GitHub Actions.',
    source: 'Source code on GitHub',
    repository: REPOSITORY,
  },
  ask: {
    label: 'Your question about Open Finance Brasil',
    placeholder: 'E.g.: How long is a consent valid?',
    counter: (length, max) => `${length}/${max} · Ctrl+Enter sends`,
    model: 'Model',
    automatic: 'Automatic',
    submit: 'Ask',
    asking: 'Searching the documents…',
    usage: (used, limit, renewsOn) => `Questions this month: ${used} of ${limit} · renews on ${renewsOn}`,
    examplesHeading: 'Try:',
    examples: [
      'How long is a consent valid?',
      'What is the status of a consent right after it is created, and what happens if the customer does not confirm it?',
      'What are the minimum transactions per minute that the institutions must support?',
      'How do I get the balance of an account through the API?',
      'Is there a test environment for the integration with Open Finance?',
    ],
    note: 'The documents are in Portuguese: the answer comes in the language of the question, keeping the original Portuguese terms.',
  },
  answer: {
    truncated: 'The answer was cut for being too long. Try a more specific question.',
    model: (model) => `Answered by ${model}`,
    tokens: (input, output) => `${input} input tokens, ${output} output`,
    sources: 'Sources',
  },
  password: {
    warning: (
      <>
        This is your password. It is shown <strong>only now</strong>: store it in a password manager before leaving
        this page.
      </>
    ),
    copy: 'Copy',
    copied: 'Copied',
    enter: 'Log in and ask a question',
    entering: 'Logging in…',
    goToLogin: 'Go to the login',
  },
  login: {
    heading: 'Log in',
    lead: 'Ask about the rules, manuals and APIs of Open Finance Brasil.',
    expired: 'Your session expired. Log in again.',
    email: 'Email',
    password: 'Password',
    submit: 'Log in',
    sending: 'Logging in…',
    signup: 'Sign up',
    activation: 'I have an activation code',
    forgot: 'I forgot my password',
  },
  signup: {
    heading: 'Sign up',
    lead: 'You will receive a code by email to activate the account. The password is generated by the system and shown only once.',
    email: 'Email',
    name: 'Name',
    birthDate: 'Date of birth',
    submit: 'Sign up',
    sending: 'Sending…',
    login: 'I have an account',
  },
  activate: {
    heading: 'Activate account',
    done: 'Account activated',
    sent: (email) => (
      <>
        We sent a code to <strong>{email}</strong>. It is valid for 30 minutes. Check the spam folder too.
      </>
    ),
    code: 'Code received by email',
    email: 'Account email (optional, to log in right after)',
    submit: 'Activate',
    sending: 'Activating…',
    resend: 'Did not get it: ask for a new code',
  },
  reset: {
    heading: 'I forgot my password',
    done: 'New password',
    lead: 'We will send a code to your email. Your current password remains valid until you confirm.',
    email: 'Email',
    submit: 'Send code',
    sending: 'Sending…',
    haveCode: 'I already have a code',
    sent: 'If the email has an account, you will receive a code in a moment.',
    code: 'Code received by email',
    confirm: 'Generate new password',
    confirming: 'Confirming…',
    back: 'Back to the login',
  },
  account: {
    heading: 'My account',
    name: 'Name',
    email: 'Email',
    birthDate: 'Date of birth',
    role: 'Role',
    admin: 'Administrator',
    user: 'User',
    registeredAt: 'Signed up',
    usageHeading: 'Usage this month',
    adminNoLimit: 'Administrators have no individual limit.',
    questions: 'Questions',
    otherCalls: 'Other API calls',
    usage: (label, used, limit) => `${label}: ${used} of ${limit}`,
    renewsOn: (date) => `The limits renew on ${date}.`,
  },
  notFound: {
    heading: 'Page not found',
    back: 'Back to the start',
  },
}

/** Texts of each language. */
export const MESSAGES = { pt, en }
