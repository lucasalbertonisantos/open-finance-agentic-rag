# Architecture

This describes the target design. The README lists what already works.

```
React -> Spring Boot -> LangGraph agents -> MCP server -> hybrid search -> pgvector
                              |
                            Claude
```

The MCP server is part of the Spring Boot application.

| Decision | Reason |
|---|---|
| One repository | One link, one README and one Docker Compose for the whole system |
| One Java application | Microservices would add complexity this size does not need |
| PostgreSQL + pgvector | Text, vectors and metadata stay in one database |
| Multilingual embeddings | Questions are in English and most sources are in Portuguese |
| Python only for agents | LangChain and LangGraph are used there; the cost is a second runtime |
| MCP between agents and search | Agents use a standard, read-only tool interface |
| Multi-agent as the last step | It stays only if evaluation shows an improvement |
| Documents outside the repository | Avoids republishing material before its license is checked |
