# Evaluation

Measures the assistant against 37 questions with gold answers written from the text of the
documents: 32 with expected sources and key facts, and 5 that the documents do not answer
(off-topic questions and prompt injection attempts).

## Phase A: search (no cost)

For each question and each search variant, asks `POST /api/admin/search` for 20 passages,
without calling the model, and checks whether the expected document and section are among them:
in the top 8 (what the model receives) and in the top 20. The variants are:

- `VECTOR`: embeddings only;
- `HYBRID`: embeddings and keywords combined by Reciprocal Rank Fusion, with the server settings;
- `HYBRID inicial`: the first hybrid search (every word, keyword weight 1, no length
  compensation);
- a grid of hybrid settings sent with each request, so no deploy is needed: keyword weight
  (0.3, 0.5, 1), largest share of the passages a searched word may appear in (5%, 10%, 20%) and
  length compensation of `ts_rank_cd` (0 none, 1 logarithm).

The summary lists one row per variant, best first, and details `VECTOR`, `HYBRID` and the best
hybrid variant. `--set basic` runs only `VECTOR` and `HYBRID`. With 37 questions, the grid is
small: prefer settings that are good in a whole region of the grid over the single best one.

| Metric | Meaning |
|---|---|
| Source recall@k | Expected sources (document and section) found in the top k, over all expected |
| Document recall@k | The same, accepting any section of the expected document |
| MRR@8 | Mean of 1 / rank of the first expected source in the top 8 (0 when absent) |
| Best similarity | Similarity of the closest passage, compared between answerable and unanswerable questions |

A section matches when it is the same or one of its subsections: `Art. 10` matches
`Art. 10 (part 2 of 3)` and `4.1` matches `4.1.1`, but `Art. 1` does not match `Art. 10` and
`Art. 15` does not match `Art. 15-A` (see `sections.py`).

### Run

Requires an administrator account. Tested with Python 3.15; only the standard library is used.

```powershell
py -3.15 -m venv eval\.venv
$env:EVAL_EMAIL = "admin@example.com"
eval\.venv\Scripts\python.exe eval\run_search.py
```

The password is typed, never stored. Each passage of the results shows its place in the vector
and in the keyword search. `EVAL_BASE_URL` points to another server, such as
`http://localhost:8080`. The results go to `eval/results/search-<date>/`: `results.jsonl` (one
line per question, with the ranks and the top passages) and `summary.md`.

Tests of the section rule: `eval\.venv\Scripts\python.exe -m unittest discover eval`

### Baseline (vector search only, 8 passages)

[`results/search-20261208-175240`](results/search-20261208-175240/summary.md):

| Metric | Top 8 | Top 20 |
|---|---|---|
| Source recall | 71% | 84% |
| Document recall | 93% | 94% |
| Questions with every source | 66% | 75% |
| MRR@8 | 0.54 | |

The search finds the right document but often not the right section: long articles that mix
subjects are diluted in their embedding, and questions with exact terms (fees, ciphers,
participation modalities) miss passages that contain those words. Questions spanning several
documents are the weakest (33% in the top 8). The best similarity of unanswerable questions
(0.812 to 0.864) overlaps the answerable ones (0.851 to 0.924), so it cannot decide alone that
the documents do not answer.

### Hybrid search (in production)

The first hybrid search, with every word of the question and full weight, was worse than the
vector one ([`results/search-20261208-184047`](results/search-20261208-184047/summary.md), MRR
0.37): common words such as "dados" match most passages and brought long, generic ones to the
top. Searching only the words present in at most 10% of the passages and weighing the keyword
list 0.5 fixed it ([`results/search-20261208-190844`](results/search-20261208-190844/summary.md)):

| Metric (top 8) | Vector | First hybrid | Hybrid |
|---|---|---|---|
| Source recall | 71% | 70% | 86% |
| Document recall | 93% | 84% | 97% |
| Questions with every source | 66% | 66% | 78% |
| MRR@8 | 0.54 | 0.37 | 0.64 |

The settings were chosen in a plateau of the grid, not at its single best point: with a word
limit of 10%, every keyword weight from 0.3 to 0.5 gives an MRR of 0.64 to 0.66 and a source
recall of 80% to 86%, with or without length compensation. A limit of 5% leaves out useful words
and one of 20% lets in common ones. Every regulation, manual and API category improved; questions
that need several documents remain the weakest (58%) and are the target of the agentic step.

## Phase B: answers (planned)

Will ask the questions to `POST /api/questions` with a fixed model and grade the answers with a
Claude judge: coverage of the key facts, whether every claim is supported by the cited passages,
and the correct refusal of the unanswerable questions.
