# open-finance-agentic-rag

An assistant, under construction, that will answer developers' questions about Open Finance Brasil
regulations, manuals and API specifications, citing the document and version used.

This is a personal study project. It is not affiliated with Open Finance Brasil or Banco Central do Brasil.

## Status

| Step | State |
|---|---|
| Base: Spring Boot, PostgreSQL + pgvector, Docker Compose | Done |
| Indexing: chunks, multilingual embeddings, metadata | Planned |
| Search: vector and hybrid | Planned |
| Accounts, authentication and monthly limits | Done |
| Answers with citations | Planned |
| Evaluation | Planned |
| MCP server | Planned |
| Agents: LangChain and LangGraph | Planned |
| React interface and CI | Planned |

## Run

Requires Docker. Set the secret that signs the access tokens (at least 32 characters) and,
optionally, the email that becomes administrator:

```
export JWT_SECRET="$(openssl rand -base64 48)"
export ADMIN_EMAIL=you@example.com
docker compose up --build
```

Health check: http://localhost:8080/actuator/health

API documentation (Swagger UI): http://localhost:8080/swagger-ui.html. To call the protected
APIs, log in and paste the `accessToken` in **Authorize**. Set `SWAGGER_ENABLED=false` to hide it.

## Accounts

Every API needs an account, except the ones that create or confirm it. The emails are written to
the log of the backend until an email provider is chosen.

1. `POST /api/users` with `email`, `name` and `birthDate` (18 or older). A code valid for 30 minutes
   is sent by email, with the usage rules. Asking again while pending sends a new code.
2. `POST /api/users/activation` with the `token` answers the generated password, shown only once.
3. `POST /api/auth/login` answers an access token (15 minutes) and a refresh token (7 days, valid
   once). Send the access token as `Authorization: Bearer <token>`; renew it with
   `POST /api/auth/refresh` and end the session with `POST /api/auth/logout`.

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

See [docs/architecture.md](docs/architecture.md) for the design and its reasons.
