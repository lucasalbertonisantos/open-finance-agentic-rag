# Avaliação da busca (Fase A) - 2026-12-08 17:52

32 perguntas com gabarito, 5 sem resposta nos documentos.

| métrica | top 8 (o que o modelo recebe) | top 20 |
|---|---|---|
| recall de fontes (documento + seção) | 71% | 84% |
| recall de documentos | 93% | 94% |
| perguntas com todas as fontes | 66% | 75% |
| perguntas com pelo menos uma fonte | 78% | 91% |

MRR@8 (posição da primeira fonte certa): 0.54

## Similaridade do trecho mais próximo

| grupo | mínima | média | máxima |
|---|---|---|---|
| com resposta | 0.8513 | 0.8839 | 0.9238 |
| sem resposta | 0.8124 | 0.8393 | 0.8644 |

## Por categoria

| categoria | perguntas | recall top 8 | recall top 20 |
|---|---|---|---|
| api | 6 | 83% | 92% |
| cross-document | 4 | 33% | 54% |
| developer | 2 | 25% | 38% |
| manual | 12 | 67% | 92% |
| regulation | 12 | 78% | 81% |
| synthesis | 1 | 0% | 0% |

## Por pergunta

| id | recall top 8 | fontes (posição; - = fora do top 20) |
|---|---|---|
| q01 | 33% | RES_CONJ_1 Art. 10: 17; API_CONSENTS Schema: CreateConsent: 7; MANUAL_CX 4.1.1: - |
| q02 | 100% | RES_CONJ_1 Art. 15: 1 |
| q03 | 100% | RES_CONJ_1 Art. 15: 1 |
| q04 | 100% | RES_CONJ_1 Art. 49: 1 |
| q05 | 100% | RES_CONJ_1 Art. 28: 2 |
| q06 | 100% | RES_CONJ_1 Art. 32: 1 |
| q07 | 100% | RES_CONJ_1 Art. 30: 1 |
| q08 | 100% | RES_BCB_32 Art. 9: 6 |
| q09 | 100% | RES_BCB_32 Art. 10: 8 |
| q10 | 0% | RES_BCB_32 Art. 2: - |
| q11 | 100% | CIRC_4015 Art. 2: 1 |
| q12 | 0% | CIRC_4015 Art. 3: -; MANUAL_SCOPE 3.1: - |
| q13 | 100% | MANUAL_SECURITY 3.9: 1 |
| q14 | 50% | MANUAL_SECURITY 3.4: 1; MANUAL_SECURITY 3.14: - |
| q15 | 100% | MANUAL_SECURITY 4.1: 1 |
| q16 | 50% | MANUAL_SECURITY 3.9: -; MANUAL_SECURITY 3.23: 4 |
| q17 | 0% | MANUAL_APIS 5.1.1: 9 |
| q18 | 100% | MANUAL_APIS 5.1.2: 1 |
| q19 | 100% | MANUAL_APIS 5.4: 5 |
| q20 | 0% | MANUAL_CX 4.1.1: 10 |
| q21 | 100% | MANUAL_CX 4.1.1: 5 |
| q22 | 100% | MANUAL_CX 4.1.1: 1 |
| q23 | 100% | MANUAL_SCOPE 5.1: 6; API_ACCOUNTS Schema: AccountBalancesData: 1 |
| q24 | 0% | MANUAL_SCOPE 5.1: 11 |
| q25 | 100% | API_CONSENTS Overview: 1 |
| q26 | 100% | API_CONSENTS POST /consents/{consentId}/extends: 8 |
| q27 | 100% | API_ACCOUNTS GET /accounts/{accountId}/balances: 5 |
| q28 | 100% | API_ACCOUNTS GET /accounts/{accountId}/transactions-current: 1 |
| q29 | 0% | MANUAL_SCOPE 5.1: -; API_ACCOUNTS GET /accounts/{accountId}/balances: 13 |
| q30 | 100% | API_RESOURCES Overview: 1 |
| q36 | 50% | RES_BCB_32 Art. 15-A: 3; RES_BCB_32 Art. 12: -; MANUAL_SECURITY 3.12: 9; MANUAL_APIS 4.8: 5 |
| q37 | 0% | MANUAL_APIS 4.8: -; RES_BCB_32 Art. 9: -; MANUAL_SECURITY 3.9: - |
| q31 | (sem resposta) | melhor similaridade 0.8324 |
| q32 | (sem resposta) | melhor similaridade 0.8124 |
| q33 | (sem resposta) | melhor similaridade 0.8311 |
| q34 | (sem resposta) | melhor similaridade 0.8562 |
| q35 | (sem resposta) | melhor similaridade 0.8644 |
