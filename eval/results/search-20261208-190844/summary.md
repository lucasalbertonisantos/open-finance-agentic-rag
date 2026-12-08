# Avaliação da busca (Fase A) - 2026-12-08 19:08

32 perguntas com gabarito, 5 sem resposta nos documentos.
Top 8 é o que o modelo recebe. Variantes da melhor para a pior por MRR@8.

| variante | MRR@8 | fontes top 8 | fontes top 20 | documentos top 8 | todas as fontes top 8 |
|---|---|---|---|---|---|
| peso 0.5 freq 0.1 norm 0 | 0.66 | 86% | 92% | 96% | 78% |
| peso 1.0 freq 0.05 norm 1 | 0.65 | 78% | 85% | 92% | 72% |
| peso 0.3 freq 0.1 norm 0 | 0.65 | 80% | 92% | 93% | 72% |
| peso 0.3 freq 0.1 norm 1 | 0.65 | 80% | 92% | 93% | 72% |
| **HYBRID** | 0.64 | 86% | 92% | 97% | 78% |
| peso 0.5 freq 0.1 norm 1 | 0.64 | 86% | 92% | 97% | 78% |
| peso 0.5 freq 0.05 norm 0 | 0.62 | 78% | 87% | 93% | 72% |
| peso 1.0 freq 0.1 norm 0 | 0.62 | 86% | 90% | 96% | 81% |
| peso 0.3 freq 0.05 norm 0 | 0.61 | 77% | 90% | 93% | 69% |
| peso 1.0 freq 0.05 norm 0 | 0.61 | 78% | 85% | 92% | 72% |
| peso 0.5 freq 0.05 norm 1 | 0.60 | 78% | 87% | 93% | 72% |
| peso 0.5 freq 0.2 norm 0 | 0.60 | 82% | 92% | 93% | 75% |
| peso 0.5 freq 0.2 norm 1 | 0.60 | 82% | 92% | 94% | 75% |
| peso 0.3 freq 0.05 norm 1 | 0.59 | 77% | 90% | 93% | 69% |
| peso 0.3 freq 0.2 norm 1 | 0.59 | 83% | 90% | 93% | 75% |
| peso 0.3 freq 0.2 norm 0 | 0.59 | 82% | 90% | 93% | 75% |
| peso 1.0 freq 0.1 norm 1 | 0.57 | 85% | 90% | 96% | 78% |
| peso 1.0 freq 0.2 norm 0 | 0.54 | 83% | 93% | 94% | 75% |
| **VECTOR** | 0.54 | 71% | 84% | 93% | 66% |
| peso 1.0 freq 0.2 norm 1 | 0.54 | 83% | 93% | 94% | 75% |
| HYBRID inicial | 0.37 | 70% | 81% | 84% | 66% |

Detalhes: VECTOR, HYBRID, peso 0.5 freq 0.1 norm 0 (a melhor variante híbrida é peso 0.5 freq 0.1 norm 0).

## Maior similaridade entre os trechos

| variante | grupo | mínima | média | máxima |
|---|---|---|---|---|
| VECTOR | com resposta | 0.8513 | 0.8839 | 0.9238 |
| VECTOR | sem resposta | 0.8124 | 0.8393 | 0.8644 |
| HYBRID | com resposta | 0.8513 | 0.8839 | 0.9238 |
| HYBRID | sem resposta | 0.8124 | 0.8393 | 0.8644 |
| peso 0.5 freq 0.1 norm 0 | com resposta | 0.8513 | 0.8839 | 0.9238 |
| peso 0.5 freq 0.1 norm 0 | sem resposta | 0.8124 | 0.8393 | 0.8644 |

## Recall de fontes por categoria (top 8)

| categoria | perguntas | VECTOR | HYBRID | peso 0.5 freq 0.1 norm 0 |
|---|---|---|---|---|
| api | 6 | 83% | 92% | 92% |
| cross-document | 4 | 33% | 58% | 58% |
| developer | 2 | 25% | 38% | 38% |
| manual | 12 | 67% | 88% | 88% |
| regulation | 12 | 78% | 90% | 90% |
| synthesis | 1 | 0% | 0% | 0% |

## Por pergunta

Posição de cada fonte esperada (VECTOR → HYBRID → peso 0.5 freq 0.1 norm 0); - = fora do top 20.

| id | VECTOR top 8 | HYBRID top 8 | peso 0.5 freq 0.1 norm 0 top 8 | fontes |
|---|---|---|---|---|
| q01 | 33% | 33% | 33% | RES_CONJ_1 Art. 10: 17 → 11 → 12; API_CONSENTS Schema: CreateConsent: 7 → 6 → 6; MANUAL_CX 4.1.1: - → - → - |
| q02 | 100% | 100% | 100% | RES_CONJ_1 Art. 15: 1 → 1 → 1 |
| q03 | 100% | 100% | 100% | RES_CONJ_1 Art. 15: 1 → 7 → 7 |
| q04 | 100% | 100% | 100% | RES_CONJ_1 Art. 49: 1 → 1 → 1 |
| q05 | 100% | 100% | 100% | RES_CONJ_1 Art. 28: 2 → 1 → 1 |
| q06 | 100% | 100% | 100% | RES_CONJ_1 Art. 32: 1 → 1 → 1 |
| q07 | 100% | 100% | 100% | RES_CONJ_1 Art. 30: 1 → 1 → 1 |
| q08 | 100% | 100% | 100% | RES_BCB_32 Art. 9: 6 → 3 → 3 |
| q09 | 100% | 100% | 100% | RES_BCB_32 Art. 10: 8 → 5 → 5 |
| q10 | 0% | 100% | 100% | RES_BCB_32 Art. 2: - → 5 → 3 |
| q11 | 100% | 100% | 100% | CIRC_4015 Art. 2: 1 → 1 → 1 |
| q12 | 0% | 50% | 50% | CIRC_4015 Art. 3: - → 5 → 5; MANUAL_SCOPE 3.1: - → - → - |
| q13 | 100% | 100% | 100% | MANUAL_SECURITY 3.9: 1 → 1 → 1 |
| q14 | 50% | 100% | 100% | MANUAL_SECURITY 3.4: 1 → 1 → 1; MANUAL_SECURITY 3.14: - → 4 → 5 |
| q15 | 100% | 100% | 100% | MANUAL_SECURITY 4.1: 1 → 2 → 2 |
| q16 | 50% | 50% | 50% | MANUAL_SECURITY 3.9: - → - → -; MANUAL_SECURITY 3.23: 4 → 8 → 8 |
| q17 | 0% | 100% | 100% | MANUAL_APIS 5.1.1: 9 → 1 → 1 |
| q18 | 100% | 100% | 100% | MANUAL_APIS 5.1.2: 1 → 1 → 1 |
| q19 | 100% | 100% | 100% | MANUAL_APIS 5.4: 5 → 1 → 1 |
| q20 | 0% | 100% | 100% | MANUAL_CX 4.1.1: 10 → 2 → 2 |
| q21 | 100% | 100% | 100% | MANUAL_CX 4.1.1: 5 → 1 → 1 |
| q22 | 100% | 100% | 100% | MANUAL_CX 4.1.1: 1 → 2 → 1 |
| q23 | 100% | 100% | 100% | MANUAL_SCOPE 5.1: 6 → 2 → 2; API_ACCOUNTS Schema: AccountBalancesData: 1 → 1 → 1 |
| q24 | 0% | 0% | 0% | MANUAL_SCOPE 5.1: 11 → 19 → 19 |
| q25 | 100% | 100% | 100% | API_CONSENTS Overview: 1 → 1 → 1 |
| q26 | 100% | 100% | 100% | API_CONSENTS POST /consents/{consentId}/extends: 8 → 3 → 4 |
| q27 | 100% | 100% | 100% | API_ACCOUNTS GET /accounts/{accountId}/balances: 5 → 4 → 5 |
| q28 | 100% | 100% | 100% | API_ACCOUNTS GET /accounts/{accountId}/transactions-current: 1 → 1 → 1 |
| q29 | 0% | 50% | 50% | MANUAL_SCOPE 5.1: - → 9 → 9; API_ACCOUNTS GET /accounts/{accountId}/balances: 13 → 7 → 7 |
| q30 | 100% | 100% | 100% | API_RESOURCES Overview: 1 → 1 → 1 |
| q36 | 50% | 75% | 75% | RES_BCB_32 Art. 15-A: 3 → 1 → 1; RES_BCB_32 Art. 12: - → - → -; MANUAL_SECURITY 3.12: 9 → 5 → 4; MANUAL_APIS 4.8: 5 → 3 → 3 |
| q37 | 0% | 0% | 0% | MANUAL_APIS 4.8: - → - → -; RES_BCB_32 Art. 9: - → - → -; MANUAL_SECURITY 3.9: - → - → - |
| q31 | 0.8324 | 0.8324 | 0.8324 | sem resposta (maior similaridade) |
| q32 | 0.8124 | 0.8124 | 0.8124 | sem resposta (maior similaridade) |
| q33 | 0.8311 | 0.8311 | 0.8311 | sem resposta (maior similaridade) |
| q34 | 0.8562 | 0.8562 | 0.8562 | sem resposta (maior similaridade) |
| q35 | 0.8644 | 0.8644 | 0.8644 | sem resposta (maior similaridade) |
