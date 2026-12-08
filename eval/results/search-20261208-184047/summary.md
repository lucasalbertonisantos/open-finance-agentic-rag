# Avaliação da busca (Fase A) - 2026-12-08 18:40

32 perguntas com gabarito, 5 sem resposta nos documentos.
Top 8 é o que o modelo recebe.

| métrica | VECTOR top 8 | HYBRID top 8 | VECTOR top 20 | HYBRID top 20 |
|---|---|---|---|---|
| recall de fontes (documento + seção) | 71% | 70% | 84% | 81% |
| recall de documentos | 93% | 84% | 94% | 97% |
| perguntas com todas as fontes | 66% | 66% | 75% | 72% |
| perguntas com pelo menos uma fonte | 78% | 75% | 91% | 88% |

MRR@8 (posição da primeira fonte certa): VECTOR 0.54, HYBRID 0.37

## Maior similaridade entre os trechos

| modo | grupo | mínima | média | máxima |
|---|---|---|---|---|
| VECTOR | com resposta | 0.8513 | 0.8839 | 0.9238 |
| VECTOR | sem resposta | 0.8124 | 0.8393 | 0.8644 |
| HYBRID | com resposta | 0.8513 | 0.8825 | 0.9238 |
| HYBRID | sem resposta | 0.8124 | 0.8393 | 0.8644 |

## Recall de fontes por categoria (top 8)

| categoria | perguntas | VECTOR | HYBRID |
|---|---|---|---|
| api | 6 | 83% | 92% |
| cross-document | 4 | 33% | 46% |
| developer | 2 | 25% | 25% |
| manual | 12 | 67% | 67% |
| regulation | 12 | 78% | 69% |
| synthesis | 1 | 0% | 0% |

## Por pergunta

Posição de cada fonte esperada por modo (VECTOR → HYBRID); - = fora do top 20.

| id | VECTOR top 8 | HYBRID top 8 | fontes |
|---|---|---|---|
| q01 | 33% | 33% | RES_CONJ_1 Art. 10: 17 → 11; API_CONSENTS Schema: CreateConsent: 7 → 4; MANUAL_CX 4.1.1: - → - |
| q02 | 100% | 100% | RES_CONJ_1 Art. 15: 1 → 2 |
| q03 | 100% | 100% | RES_CONJ_1 Art. 15: 1 → 6 |
| q04 | 100% | 100% | RES_CONJ_1 Art. 49: 1 → 2 |
| q05 | 100% | 0% | RES_CONJ_1 Art. 28: 2 → - |
| q06 | 100% | 100% | RES_CONJ_1 Art. 32: 1 → 2 |
| q07 | 100% | 100% | RES_CONJ_1 Art. 30: 1 → 1 |
| q08 | 100% | 100% | RES_BCB_32 Art. 9: 6 → 8 |
| q09 | 100% | 100% | RES_BCB_32 Art. 10: 8 → 7 |
| q10 | 0% | 100% | RES_BCB_32 Art. 2: - → 7 |
| q11 | 100% | 0% | CIRC_4015 Art. 2: 1 → - |
| q12 | 0% | 0% | CIRC_4015 Art. 3: - → -; MANUAL_SCOPE 3.1: - → - |
| q13 | 100% | 0% | MANUAL_SECURITY 3.9: 1 → 9 |
| q14 | 50% | 0% | MANUAL_SECURITY 3.4: 1 → 10; MANUAL_SECURITY 3.14: - → - |
| q15 | 100% | 0% | MANUAL_SECURITY 4.1: 1 → 13 |
| q16 | 50% | 0% | MANUAL_SECURITY 3.9: - → -; MANUAL_SECURITY 3.23: 4 → 11 |
| q17 | 0% | 100% | MANUAL_APIS 5.1.1: 9 → 7 |
| q18 | 100% | 100% | MANUAL_APIS 5.1.2: 1 → 1 |
| q19 | 100% | 100% | MANUAL_APIS 5.4: 5 → 3 |
| q20 | 0% | 100% | MANUAL_CX 4.1.1: 10 → 3 |
| q21 | 100% | 100% | MANUAL_CX 4.1.1: 5 → 1 |
| q22 | 100% | 100% | MANUAL_CX 4.1.1: 1 → 1 |
| q23 | 100% | 100% | MANUAL_SCOPE 5.1: 6 → 2; API_ACCOUNTS Schema: AccountBalancesData: 1 → 6 |
| q24 | 0% | 100% | MANUAL_SCOPE 5.1: 11 → 6 |
| q25 | 100% | 100% | API_CONSENTS Overview: 1 → 1 |
| q26 | 100% | 100% | API_CONSENTS POST /consents/{consentId}/extends: 8 → 4 |
| q27 | 100% | 100% | API_ACCOUNTS GET /accounts/{accountId}/balances: 5 → 6 |
| q28 | 100% | 100% | API_ACCOUNTS GET /accounts/{accountId}/transactions-current: 1 → 3 |
| q29 | 0% | 50% | MANUAL_SCOPE 5.1: - → 7; API_ACCOUNTS GET /accounts/{accountId}/balances: 13 → - |
| q30 | 100% | 100% | API_RESOURCES Overview: 1 → 1 |
| q36 | 50% | 50% | RES_BCB_32 Art. 15-A: 3 → 1; RES_BCB_32 Art. 12: - → -; MANUAL_SECURITY 3.12: 9 → 18; MANUAL_APIS 4.8: 5 → 5 |
| q37 | 0% | 0% | MANUAL_APIS 4.8: - → -; RES_BCB_32 Art. 9: - → -; MANUAL_SECURITY 3.9: - → - |
| q31 | 0.8324 | 0.8324 | sem resposta (maior similaridade) |
| q32 | 0.8124 | 0.8124 | sem resposta (maior similaridade) |
| q33 | 0.8311 | 0.8311 | sem resposta (maior similaridade) |
| q34 | 0.8562 | 0.8562 | sem resposta (maior similaridade) |
| q35 | 0.8644 | 0.8644 | sem resposta (maior similaridade) |
