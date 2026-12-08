# Frontend

Web interface of the assistant: a public home page that explains the project, account creation
and activation, login, password reset, questions with the cited sources, and the usage of the
month, in Portuguese and English. Built with React 19, TypeScript and Vite.

## Run

Requires Node.js 26 or later.

```sh
npm ci
npm run dev
```

Open http://localhost:5173. The Vite server forwards `/api` to the production API
(https://rag.lucasalbertoni.dev), so no backend is needed locally. For a local backend:

```sh
API_TARGET=http://localhost:8080 npm run dev
```

## Scripts

| Script | Purpose |
|---|---|
| `npm run dev` | Development server with hot reload |
| `npm test` | Unit tests (Vitest + Testing Library) |
| `npm run test:coverage` | Tests with the coverage report and minimum (80% of lines, 75% of branches) |
| `npm run lint` | Lint with Oxlint |
| `npm run build` | Type check and production build in `dist/` |

## Structure

```
src/
  api/          HTTP client, endpoints and types of the backend API
  auth/         session: access token, renewal by cookie, AuthProvider, useAuth, RequireAuth
  components/   pieces shared by the pages (layout, answer, citations, generated password, alerts)
  pages/        one component per route
  i18n/         language detection, texts in Portuguese and English, I18nProvider, useI18n
  utils/        formatting and error messages
  test/         test setup, fake API and render helper
```

Tests sit next to the code they test (`*.test.ts(x)`) and go through the whole interface, as a
user would: they render the routes with a fake API in place of `fetch`.

| Route | Page | Login |
|---|---|---|
| `/` | Home: what it is, how to try it, how it works, measured results | No |
| `/cadastro` | Create an account | No |
| `/ativar` | Paste the code of the email; shows the generated password and logs in | No |
| `/login` | Log in | No |
| `/nova-senha` | Ask for a code, or paste one, to get a new password | No |
| `/perguntar` | Ask, with examples, the answer, its sources and the usage of the month | Yes |
| `/conta` | Profile and usage | Yes |

## Languages

- Portuguese for a browser in Portuguese, English for any other language. The picker in the
  header changes it, and the choice stays in `localStorage` for the next visits.
- The texts live in `i18n/messages.tsx`, without a library: the Portuguese object defines the
  shape and the English one is typed with it, so a missing text is a compile error.
- The model answers in the language of the question. The documents are in Portuguese, so the
  citations stay in Portuguese.

## Session

- The access token (15 minutes) lives only in memory.
- The refresh token (7 days) never reaches JavaScript: the backend sets it in an HttpOnly,
  Secure, SameSite=Strict cookie limited to `/api/auth`. A script injected in the page cannot
  read it. A reload renews the access token with that cookie.
- `localStorage` keeps only a hint that a session may exist, so a visitor who never logged in
  does not call the renewal.
- The access token is renewed 30 seconds before it expires, and once more after a 401.
- The backend accepts each refresh token once and revokes every session when one is reused, so a
  single renewal runs at a time and concurrent requests wait for it.
- When the renewal is refused, the user goes to the login with a notice; logout also revokes the
  token in the backend.

## Production

`Dockerfile` builds the site and copies it into a Caddy image, which serves it and sends `/api`,
Swagger and the health check to the backend (see `deploy/Caddyfile`). The site is on the same
address as the API, so there is no CORS, and the cookie stays first-party. The Content Security
Policy allows only files of the same address, without inline scripts or styles.
