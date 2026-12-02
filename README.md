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
| Answers with citations | Planned |
| Evaluation | Planned |
| MCP server | Planned |
| Agents: LangChain and LangGraph | Planned |
| React interface and CI | Planned |

## Run

Requires Docker.

```
docker compose up --build
```

Health check: http://localhost:8080/actuator/health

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
