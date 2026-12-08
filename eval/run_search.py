"""Phase A of the evaluation: the quality of the search, without calling the model (no cost).

For each question, asks the API for the closest passages and checks whether the expected
documents and sections are among them, at the number of passages the model receives (8) and at
a larger number (20), to tell whether only raising it would help.

Usage: python eval/run_search.py
Output: eval/results/search-<date>/results.jsonl and summary.md
"""

import json
import statistics
import sys
from datetime import datetime
from pathlib import Path

from api_client import ApiClient
from sections import source_matches

EVAL_DIR = Path(__file__).resolve().parent
TOP_K = 8
WIDE_K = 20


def grade(case, passages):
    """Measures one question: which expected sources came, in which rank, and the similarities."""
    result = {
        "id": case["id"],
        "tags": case["tags"],
        "question": case["question"],
        "expect_not_found": case["expect_not_found"],
        "best_similarity": passages[0]["similarity"] if passages else None,
        "top": [f'{p["document"]} | {p["section"]} | {p["similarity"]:.4f}' for p in passages[:TOP_K]],
    }
    if case["expect_not_found"]:
        return result
    sources = []
    for expected in case["expected_sources"]:
        rank = next((i + 1 for i, p in enumerate(passages) if source_matches(expected, p)), None)
        document_rank = next((i + 1 for i, p in enumerate(passages) if p["document"] == expected["document"]), None)
        sources.append({**expected, "rank": rank, "document_rank": document_rank})
    ranks = [s["rank"] for s in sources if s["rank"] is not None]
    result["sources"] = sources
    for k in (TOP_K, WIDE_K):
        found = [s for s in sources if s["rank"] is not None and s["rank"] <= k]
        documents = [s for s in sources if s["document_rank"] is not None and s["document_rank"] <= k]
        result[f"recall@{k}"] = len(found) / len(sources)
        result[f"document_recall@{k}"] = len(documents) / len(sources)
    result["first_rank"] = min(ranks) if ranks else None
    return result


def summarize(results, started):
    """Writes the summary in Markdown, in Portuguese for the review."""
    positives = [r for r in results if not r["expect_not_found"]]
    negatives = [r for r in results if r["expect_not_found"]]

    def mean(values):
        return statistics.mean(values) if values else 0.0

    def percent(value):
        return f"{value * 100:.0f}%"

    lines = [f"# Avaliação da busca (Fase A) - {started}", "",
             f"{len(positives)} perguntas com gabarito, {len(negatives)} sem resposta nos documentos.", "",
             "| métrica | top 8 (o que o modelo recebe) | top 20 |", "|---|---|---|"]
    for label, key in (("recall de fontes (documento + seção)", "recall"),
                       ("recall de documentos", "document_recall")):
        lines.append(f"| {label} | {percent(mean([r[f'{key}@{TOP_K}'] for r in positives]))} "
                     f"| {percent(mean([r[f'{key}@{WIDE_K}'] for r in positives]))} |")
    for label, test in (("perguntas com todas as fontes", lambda v: v == 1),
                        ("perguntas com pelo menos uma fonte", lambda v: v > 0)):
        lines.append(f"| {label} | {percent(mean([test(r[f'recall@{TOP_K}']) for r in positives]))} "
                     f"| {percent(mean([test(r[f'recall@{WIDE_K}']) for r in positives]))} |")
    reciprocal = [1 / r["first_rank"] if r["first_rank"] and r["first_rank"] <= TOP_K else 0 for r in positives]
    lines += ["", f"MRR@{TOP_K} (posição da primeira fonte certa): {mean(reciprocal):.2f}", ""]

    lines += ["## Similaridade do trecho mais próximo", "",
              "| grupo | mínima | média | máxima |", "|---|---|---|---|"]
    for label, group in (("com resposta", positives), ("sem resposta", negatives)):
        values = [r["best_similarity"] for r in group if r["best_similarity"] is not None]
        if values:
            lines.append(f"| {label} | {min(values):.4f} | {mean(values):.4f} | {max(values):.4f} |")

    tags = sorted({t for r in positives for t in r["tags"]})
    lines += ["", "## Por categoria", "", "| categoria | perguntas | recall top 8 | recall top 20 |",
              "|---|---|---|---|"]
    for tag in tags:
        group = [r for r in positives if tag in r["tags"]]
        lines.append(f"| {tag} | {len(group)} | {percent(mean([r[f'recall@{TOP_K}'] for r in group]))} "
                     f"| {percent(mean([r[f'recall@{WIDE_K}'] for r in group]))} |")

    lines += ["", "## Por pergunta", "", "| id | recall top 8 | fontes (posição; - = fora do top 20) |",
              "|---|---|---|"]
    for r in positives:
        sources = "; ".join(f'{s["document"]} {s["section"]}: {s["rank"] or "-"}' for s in r["sources"])
        lines.append(f'| {r["id"]} | {percent(r[f"recall@{TOP_K}"])} | {sources} |')
    for r in negatives:
        lines.append(f'| {r["id"]} | (sem resposta) | melhor similaridade {r["best_similarity"]:.4f} |')
    return "\n".join(lines) + "\n"


def main():
    cases = json.loads((EVAL_DIR / "cases.json").read_text(encoding="utf-8"))
    started = datetime.now().strftime("%Y-%m-%d %H:%M")
    client = ApiClient()
    client.login()
    # Created only after a successful login, so a failed attempt leaves no empty folder
    out = EVAL_DIR / "results" / ("search-" + datetime.now().strftime("%Y%m%d-%H%M%S"))
    out.mkdir(parents=True)
    results, errors = [], []
    for case in cases:
        try:
            passages = client.search(case["question"], WIDE_K)
        except Exception as error:  # one failed question must not lose the others
            errors.append({"id": case["id"], "error": str(error)})
            print(f'{case["id"]}: ERRO {error}', file=sys.stderr)
            continue
        result = grade(case, passages)
        results.append(result)
        recall = "sem resposta" if case["expect_not_found"] else f'{result[f"recall@{TOP_K}"]:.0%}'
        print(f'{case["id"]}: recall top {TOP_K} {recall}, melhor similaridade {result["best_similarity"]:.4f}')

    with open(out / "results.jsonl", "w", encoding="utf-8") as file:
        for result in results:
            file.write(json.dumps(result, ensure_ascii=False) + "\n")
    if errors:
        (out / "errors.json").write_text(json.dumps(errors, ensure_ascii=False, indent=1), encoding="utf-8")
    (out / "summary.md").write_text(summarize(results, started), encoding="utf-8")
    print(f"\nResumo: {out / 'summary.md'}" + (f" ({len(errors)} erros)" if errors else ""))


if __name__ == "__main__":
    main()
