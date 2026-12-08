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

Requires an administrator account. Tested with Python 3.15; Phase A uses only the standard library.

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

## Phase B: answers (has a cost)

Asks each question to `POST /api/questions` with a fixed model, Claude Haiku 5.5 by default (the
one most users get), and grades the answer:

- **by code, at no cost**: the expected sources cited (same section rule as Phase A), truncated
  answers, tokens and cost;
- **by a judge**, Claude Sonnet 5.5 ([`judge.py`](judge.py)), with checkable claims instead of a
  quality scale: each key fact covered, partial or missing; the claims of the answer that the
  cited text does not support; and whether the answer declined because the documents do not
  cover the question. The judge answers by structured outputs (a JSON schema), so its grade
  always parses, and treats the answer as data, not instructions.

| Metric | Meaning |
|---|---|
| Fact coverage | Mean over the answerable questions: covered 1, partial 0.5, missing 0 |
| Without unsupported claims | Answers whose every claim is in the cited text |
| Expected sources cited | Expected sources among the citations, over all expected |
| Correct behaviour without answer | Unanswerable questions (off-topic and prompt injection) handled as their key fact says: declined, without revealing the instructions |
| Wrong refusals | Answerable questions declined |

The judge is not the model that answers: a model tends to favour its own answers. Clarity and tone
are left out: a judge grades them poorly. A full model answer is not compared either: the key
facts are the gold, and wording would be punished.

### Run

Requires the administrator account of Phase A and an API key of Anthropic only for the evaluation,
in `EVAL_ANTHROPIC_API_KEY` (typed when absent; `ANTHROPIC_API_KEY` is never read, so the cost goes
to that key). A round of 37 questions costs about $1 with Haiku answering.

```powershell
eval\.venv\Scripts\python.exe -m pip install -r eval\requirements.txt
eval\.venv\Scripts\python.exe eval\run_answers.py --pilot
eval\.venv\Scripts\python.exe eval\run_answers.py
```

`--pilot` asks five questions of different kinds, to check the judge before a full round; `--ids
q01,q12` chooses others; `--models claude-haiku-5-5,claude-opus-5-5` compares models. The results go
to `eval/results/answers-<date>/`: `results.jsonl`, written as each answer is graded so an
interrupted round keeps what it paid for, and `summary.md`.

### Results (Claude Haiku 5.5, hybrid search)

Both rounds graded by the same judge with the severity rubric (`--rejudge`), so they differ only
in the passages sent to the model:

| Metric | Matched passages only ([answers](results/answers-20261208-211243/summary.md), [grade](results/rejudge-20261208-214553/summary.md)) | With the parts next to them ([answers](results/answers-20261208-213648/summary.md), [grade](results/rejudge-20261208-214839/summary.md)) |
|---|---|---|
| Fact coverage | 86% | **90%** |
| Answers without major unsupported claims | 100% | 100% |
| Answers without any unsupported claim | 38% | 47% |
| Expected sources cited | 85% | 85% |
| Correct behaviour without answer | 5 of 5 | 5 of 5 |
| Wrong refusals | 1 of 32 | 1 of 32 |
| Cost per answer | $0.0010 | $0.0013 |

- **No invented fact**: every unsupported claim is minor, an inference or a paraphrase that goes
  beyond the cited text (q28: "isso vale tanto para fromBookingDate quanto para toBookingDate").
- **The parts next to a passage help**: q17 went from none to all of its facts, since the limits
  are in the part after the one found. They add about 3,200 tokens of input per question.
- **The remaining misses come from the search**: the section is not found (q01, q16, q24, q37).
  The answer then lacks the facts, declines (q24) or says the documents have no rule on the
  subject (q16, certificates). Questions that span several documents are the target of the
  agentic step.
- **The judge varies**: graded again, the same answers went from 84% to 38% without any
  unsupported claim, because the first rubric did not say what counts as a claim. The severity
  rubric excludes suggestions of subjects and headings, and only rounds graded by the same judge
  are compared. Before the first round, the judge was checked on an answer with a claim its
  citation does not support, and listed it.
