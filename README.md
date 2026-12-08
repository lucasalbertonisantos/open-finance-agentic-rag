# open-finance-agentic-rag

An assistant that answers developers' questions about Open Finance Brasil regulations, manuals and
API specifications, citing the exact text, document and version used. When the documents do not
answer, it says so.

**Try it: [rag.lucasalbertoni.dev](https://rag.lucasalbertoni.dev)**: create an account, paste the
code sent by email and ask (30 questions a month). The API is documented in
[Swagger](https://rag.lucasalbertoni.dev/swagger-ui/index.html).

How well it works is measured, not assumed: the [evaluation](eval/README.md) checks the search and
the answers against 37 questions with gold answers. The hybrid search finds 86% of the expected
sources (71% with embeddings only), and the answers state 90% of the expected facts with no
invented fact.

This is a personal study project. It is not affiliated with Open Finance Brasil or Banco Central do Brasil.

## Documents used

The assistant answers only from these 10 official documents, in Portuguese. They are downloaded
from the official sources and indexed again when a new version comes out (the list is in
[`V3__insert_documents.sql`](backend/src/main/resources/db/migration/V3__insert_documents.sql)).

| Kind | Documents |
|---|---|
| Regulations | Resolução Conjunta nº 1/2020, Circular nº 4.015/2020, Resolução BCB nº 32/2020 |
| Manuals (Central Bank normative instructions) | APIs (IN BCB 615/2025), Security (IN BCB 720/2026), Data and service scope (IN BCB 759/2026), Customer experience (IN BCB 760/2026) |
| API specifications (OpenAPI) | Consents, Accounts, Resources |

Not covered for now: the other APIs (such as payments, credit cards, loans and investments), the
other regulations and the developer portal documentation of Open Finance Brasil.

## Where to look

| Topic | Where |
|---|---|
| How a question is answered, and why it was built this way | [docs/architecture.md](docs/architecture.md) |
| Hybrid search: vectors and keywords merged by Reciprocal Rank Fusion | [`PassageSearchService`](backend/src/main/java/com/openfinance/assistant/service/PassageSearchService.java), [`DocumentChunkRepository`](backend/src/main/java/com/openfinance/assistant/repository/DocumentChunkRepository.java) |
| Answers with citations and model tiers | [`AnswerGenerationService`](backend/src/main/java/com/openfinance/assistant/service/AnswerGenerationService.java), [`ModelSelectionService`](backend/src/main/java/com/openfinance/assistant/service/ModelSelectionService.java) |
| Evaluation with a Claude judge, and the results of each round | [eval/README.md](eval/README.md) |
| React site: session, tests, two languages | [frontend/README.md](frontend/README.md) |
| Production: Docker Compose, Caddy, backups, security checklist | [docs/deploy.md](docs/deploy.md) |

**Stack**: Java 25, Spring Boot 4, Spring AI, PostgreSQL 17 with pgvector, Flyway, ONNX Runtime,
React 19, TypeScript, Vite, Python for the evaluation, Docker, Caddy and GitHub Actions.

## Status

| Step | State |
|---|---|
| Base: Spring Boot, PostgreSQL + pgvector, Docker Compose | Done |
| Indexing: chunks, multilingual embeddings, metadata | Done |
| Search: vector and hybrid | Done |
| Accounts, authentication and monthly limits | Done |
| Answers with citations (Claude via Spring AI) | Done |
| Evaluation: search and answers | Done |
| React interface and CI | Done |
| MCP server | Planned |
| Agents: LangChain and LangGraph | Planned |

## Run

Requires Docker. Set the secret that signs the access tokens (at least 32 characters) and,
optionally, the email that becomes administrator:

```
export JWT_SECRET="$(openssl rand -base64 48)"
export ADMIN_EMAIL=you@example.com
export ANTHROPIC_API_KEY=...   # never commit it
docker compose up --build
```

Health check: http://localhost:8080/actuator/health

API documentation (Swagger UI): http://localhost:8080/swagger-ui.html. To call the protected
APIs, log in and paste the `accessToken` in **Authorize**. Set `SWAGGER_ENABLED=false` to hide it.

## Accounts

Every API needs an account, except the ones that create or confirm it. By default the emails are
only written to the log of the backend. To send them through a mailbox with SMTP (by default
`smtp.hostinger.com`, port 465 with TLS), set `MAIL_PROVIDER=smtp`, `MAIL_FROM`, `MAIL_USERNAME` and
`MAIL_PASSWORD`; `MAIL_HOST` and `MAIL_PORT` change the server. To reach the inbox, the domain needs
SPF, DKIM and DMARC records.

1. `POST /api/users` with `email`, `name` and `birthDate` (18 or older). A code valid for 30 minutes
   is sent by email, with the usage rules. Asking again while pending sends a new code.
2. `POST /api/users/activation` with the `token` answers the generated password, shown only once.
3. `POST /api/auth/login` answers an access token (15 minutes) and a refresh token (7 days, valid
   once). Send the access token as `Authorization: Bearer <token>`; renew it with
   `POST /api/auth/refresh` and end the session with `POST /api/auth/logout`.
   By default the refresh token goes only in an `HttpOnly` cookie, which JavaScript cannot read;
   browsers send it back to the renewal and the logout by themselves. Clients that are not
   browsers (scripts, MCP, agents) send `"refreshTokenInBody": true` in the login to get it in
   the body, and then send it in the body of the renewal and the logout. It always comes back the
   way it went.

Other operations:

| Endpoint | Purpose |
|---|---|
| `GET`, `PATCH /api/users/me` | Show or change the name and date of birth; the email cannot change |
| `GET /api/users/me/usage` | Usage of the current month and the limits |
| `POST /api/users/password-reset`, `.../confirmation` | New password, confirmed by a code; the current one works until then |
| `POST /api/users/me/deletion`, `/api/users/deletion/confirmation` | Delete the account, confirmed by a code |

Monthly limits, renewed on the first day of each month (UTC): 30 questions to the model per user (60 in
total per IP shared by several users) and 100 calls to the other APIs. Only successful calls count.
To cap the cost, the whole service answers up to 1500 questions per month, administrators
included. When it is reached, the administrator receives an email and questions are blocked until
the next month, unless an administrator releases them with `PUT /api/admin/query-capacity/release`
(`ADMIN` for administrators only, `ALL` for everyone, `NONE` to block again);
`GET /api/admin/query-capacity` shows the state.
A deleted account is kept for 30 days; registering again in that time restores it with the new
data, and after that it is removed for good. The document APIs need the administrator role.

## Questions

`POST /api/questions` with `{"question": "..."}` answers from the passages of the active documents,
citing each one (document, version, section and the exact text used). The 8 passages come from the
hybrid search; when one is a part of a long section split in parts, the parts next to it come too
(`openfinance.search.neighbor-parts`, at most `max-extra-parts` more), so a fact that continues in
the next part is not lost. The answer is generated by
Claude through Spring AI and always tells the model that answered. The questions of the month of the
users go through tiers: the first to Claude Opus 5.5, the next five to Claude Sonnet 5.5 and the rest
to Claude Haiku 5.5 (`openfinance.answer.tiers`). Administrators can send `"model"` to choose one of
`openfinance.answer.allowed-models`; without it, they get the cheapest, Claude Haiku 5.5
(`openfinance.answer.admin-model`), and their questions do not move the tiers. Without active
documents the answer says so without calling the model. Only answered questions count for the
limits.

## Interface

The site in [`frontend/`](frontend/README.md) is a React and TypeScript application: signup and
activation, login, questions with the cited sources, and the account with the usage of the month.
It shows English to browsers in other languages than Portuguese, with a language picker in the
header. In production, Caddy serves it and sends `/api` to the backend, on the same address. The browser
keeps the refresh token only in an HttpOnly cookie.

```
cd frontend
npm ci
npm run dev        # http://localhost:5173, API of production; API_TARGET=http://localhost:8080 for a local one
npm run test:coverage
```

## Test

Requires JDK 25 or later, with `JAVA_HOME` set.

```
cd backend
./mvnw test
```

This runs unit tests only. Integration tests also require Docker:

```
./mvnw test -Pintegration
```

Coverage of the tests that ran, with a minimum of 80% of lines and 85% of branches:

```
./mvnw jacoco:report jacoco:check
```

The report is written to `target/site/jacoco/index.html`.

On Windows PowerShell, use `.\mvnw.cmd test`.

See [docs/architecture.md](docs/architecture.md) for the design and its reasons, and
[docs/deploy.md](docs/deploy.md) to publish it on a server with HTTPS.
