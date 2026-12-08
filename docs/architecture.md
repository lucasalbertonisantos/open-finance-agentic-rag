# Architecture

## Today

```
Browser ──HTTPS──▶ Caddy ──┬── /            React site (static files)
                           └── /api/* ──▶ Spring Boot ──▶ PostgreSQL + pgvector
                                              │
                                              ├──▶ Claude (Anthropic API, through Spring AI)
                                              └──▶ SMTP (account codes)
```

A question goes through these steps:

1. **Access**: the JWT is checked and the monthly limits are counted
   ([`UsageLimitService`](../backend/src/main/java/com/openfinance/assistant/service/UsageLimitService.java)).
2. **Embedding**: the question becomes a vector with multilingual-e5-small, run locally with ONNX
   ([`EmbeddingService`](../backend/src/main/java/com/openfinance/assistant/service/EmbeddingService.java)).
3. **Hybrid search**: two rankings in PostgreSQL, one by vector similarity (pgvector) and one by
   the rare words of the question (full-text search, words found in few passages), merged by
   Reciprocal Rank Fusion. The parts next to a passage of a long section come too
   ([`PassageSearchService`](../backend/src/main/java/com/openfinance/assistant/service/PassageSearchService.java),
   [`DocumentChunkRepository`](../backend/src/main/java/com/openfinance/assistant/repository/DocumentChunkRepository.java)).
4. **Answer**: Claude receives the original question and the passages, answers only from them and
   cites the exact text of each one. The model depends on the usage of the month: Opus, then
   Sonnet, then Haiku
   ([`AnswerGenerationService`](../backend/src/main/java/com/openfinance/assistant/service/AnswerGenerationService.java),
   [`ModelSelectionService`](../backend/src/main/java/com/openfinance/assistant/service/ModelSelectionService.java)).

The documents are downloaded from the official sources, split by article, manual section or API
endpoint, and indexed again when a new version comes out
([`DocumentIngestionService`](../backend/src/main/java/com/openfinance/assistant/service/DocumentIngestionService.java),
[`DocumentUpdateScheduler`](../backend/src/main/java/com/openfinance/assistant/service/DocumentUpdateScheduler.java)).

The [evaluation](../eval/README.md) measures each change: recall and MRR of the search, and the
answers graded by a Claude judge against expected facts.

## Decisions

| Decision | Reason |
|---|---|
| One repository | One link, one README and one Docker Compose for the whole system |
| One Java application | Microservices would add complexity this size does not need |
| PostgreSQL + pgvector | Text, vectors and metadata stay in one database; the keyword search uses the same table |
| Multilingual embeddings, run locally | Questions may be in English and the sources are in Portuguese; no cost per call |
| Hybrid search with RRF | Embeddings alone missed exact terms (article numbers, field names); recall went from 71% to 86% |
| Neighbor parts of split sections | A fact that continues in the next part is not lost; facts in the answers went from 86% to 90% |
| Answers only from cited passages | Each claim can be checked; with no passage that answers, the model says it does not know |
| Model tiers per month | The best model for the first questions of each user, the cheapest for the rest; a monthly cap limits the cost |
| Measured with an evaluation set | Changes are kept only when the numbers improve; a Claude judge grades the answers |
| Refresh token in an HttpOnly cookie | A script injected in the page cannot steal the session; site and API on the same address need no CORS |
| Caddy in front | Automatic HTTPS, security headers and the site and the API on one address |
| Full documents outside the repository | The index is built from the official sources; tests use small copies of official acts and API specifications, with their notices |

## Next

```
React -> Spring Boot -> LangGraph agents -> MCP server -> hybrid search -> pgvector
                              |
                            Claude
```

| Step | Reason |
|---|---|
| MCP server in the Spring Boot application | Agents and other clients use the search through a standard, read-only tool interface |
| Python only for the agents | LangChain and LangGraph are used there; the cost is a second runtime |
| Multi-agent as the last step | It stays only if the evaluation shows an improvement |
