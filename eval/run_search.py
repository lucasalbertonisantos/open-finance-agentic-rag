"""Phase A of the evaluation: the quality of the search, without calling the model (no cost).

For each question and each search mode (VECTOR and HYBRID by default), asks the API for the
passages and checks whether the expected documents and sections are among them, at the number of
passages the model receives (8) and at a larger number (20), to tell whether only raising it
would help. The summary puts the modes side by side.

Usage: python eval/run_search.py [--modes VECTOR,HYBRID]
Output: eval/results/search-<date>/results.jsonl and summary.md
"""

import argparse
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
MODES = ("VECTOR", "HYBRID")


def grade(case, passages, mode):
    """Measures one question in one mode: which expected sources came, in which rank, and the similarities."""
    result = {
        "id": case["id"],
        "mode": mode,
        "tags": case["tags"],
        "question": case["question"],
        "expect_not_found": case["expect_not_found"],
        # The largest similarity: in the hybrid search the first passage is not always the closest
        "best_similarity": max((p["similarity"] for p in passages), default=None),
        "top": [describe(p) for p in passages[:TOP_K]],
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


def describe(passage):
    """One line per passage: document, section, similarity and its place in each search."""
    places = f'vetor {passage.get("vectorRank") or "-"}, palavras {passage.get("keywordRank") or "-"}'
    return f'{passage["document"]} | {passage["section"]} | {passage["similarity"]:.4f} | {places}'


def mean(values):
    return statistics.mean(values) if values else 0.0


def percent(value):
    return f"{value * 100:.0f}%"


def summarize(results, started):
    """Writes the summary in Markdown, in Portuguese for the review, with the modes side by side."""
    modes = [m for m in MODES if any(r["mode"] == m for r in results)]
    by_mode = {m: [r for r in results if r["mode"] == m] for m in modes}
    positives = {m: [r for r in by_mode[m] if not r["expect_not_found"]] for m in modes}
    negatives = {m: [r for r in by_mode[m] if r["expect_not_found"]] for m in modes}
    first = modes[0]

    columns = [(m, k) for k in (TOP_K, WIDE_K) for m in modes]
    header = " | ".join(f"{m} top {k}" for m, k in columns)
    lines = [f"# Avaliação da busca (Fase A) - {started}", "",
             f"{len(positives[first])} perguntas com gabarito, {len(negatives[first])} sem resposta nos documentos.",
             f"Top {TOP_K} é o que o modelo recebe.", "",
             f"| métrica | {header} |", "|---|" + "---|" * len(columns)]
    for label, key in (("recall de fontes (documento + seção)", "recall"),
                       ("recall de documentos", "document_recall")):
        cells = " | ".join(percent(mean([r[f"{key}@{k}"] for r in positives[m]])) for m, k in columns)
        lines.append(f"| {label} | {cells} |")
    for label, test in (("perguntas com todas as fontes", lambda v: v == 1),
                        ("perguntas com pelo menos uma fonte", lambda v: v > 0)):
        cells = " | ".join(percent(mean([test(r[f"recall@{k}"]) for r in positives[m]])) for m, k in columns)
        lines.append(f"| {label} | {cells} |")
    mrr = ", ".join(f"{m} {mean([reciprocal_rank(r) for r in positives[m]]):.2f}" for m in modes)
    lines += ["", f"MRR@{TOP_K} (posição da primeira fonte certa): {mrr}", ""]

    lines += ["## Maior similaridade entre os trechos", "",
              "| modo | grupo | mínima | média | máxima |", "|---|---|---|---|---|"]
    for m in modes:
        for label, group in (("com resposta", positives[m]), ("sem resposta", negatives[m])):
            values = [r["best_similarity"] for r in group if r["best_similarity"] is not None]
            if values:
                lines.append(f"| {m} | {label} | {min(values):.4f} | {mean(values):.4f} | {max(values):.4f} |")

    tags = sorted({t for r in positives[first] for t in r["tags"]})
    lines += ["", f"## Recall de fontes por categoria (top {TOP_K})", "",
              "| categoria | perguntas | " + " | ".join(modes) + " |", "|---|---|" + "---|" * len(modes)]
    for tag in tags:
        cells = " | ".join(percent(mean([r[f"recall@{TOP_K}"] for r in positives[m] if tag in r["tags"]]))
                           for m in modes)
        count = len([r for r in positives[first] if tag in r["tags"]])
        lines.append(f"| {tag} | {count} | {cells} |")

    lines += ["", "## Por pergunta", "",
              f"Posição de cada fonte esperada por modo ({' → '.join(modes)}); - = fora do top {WIDE_K}.", "",
              "| id | " + " | ".join(f"{m} top {TOP_K}" for m in modes) + " | fontes |",
              "|---|" + "---|" * len(modes) + "---|"]
    index = {(r["id"], r["mode"]): r for r in results}
    for r in positives[first]:
        recalls = " | ".join(percent(index[(r["id"], m)][f"recall@{TOP_K}"]) for m in modes)
        sources = []
        for position, source in enumerate(r["sources"]):
            ranks = " → ".join(str(index[(r["id"], m)]["sources"][position]["rank"] or "-") for m in modes)
            sources.append(f'{source["document"]} {source["section"]}: {ranks}')
        lines.append(f'| {r["id"]} | {recalls} | {"; ".join(sources)} |')
    for r in negatives[first]:
        similarities = " | ".join(f'{index[(r["id"], m)]["best_similarity"]:.4f}' for m in modes)
        lines.append(f'| {r["id"]} | {similarities} | sem resposta (maior similaridade) |')
    return "\n".join(lines) + "\n"


def reciprocal_rank(result):
    """1 / rank of the first expected source, or 0 when it is not in the top 8."""
    rank = result["first_rank"]
    return 1 / rank if rank and rank <= TOP_K else 0


def main():
    parser = argparse.ArgumentParser(description="Avalia a busca de trechos (Fase A).")
    parser.add_argument("--modes", default=",".join(MODES), help="modos separados por vírgula: VECTOR,HYBRID")
    modes = [m.strip().upper() for m in parser.parse_args().modes.split(",") if m.strip()]
    unknown = [m for m in modes if m not in MODES]
    if unknown:
        parser.error(f"modo desconhecido: {', '.join(unknown)}")

    cases = json.loads((EVAL_DIR / "cases.json").read_text(encoding="utf-8"))
    started = datetime.now().strftime("%Y-%m-%d %H:%M")
    client = ApiClient()
    client.login()
    # Created only after a successful login, so a failed attempt leaves no empty folder
    out = EVAL_DIR / "results" / ("search-" + datetime.now().strftime("%Y%m%d-%H%M%S"))
    out.mkdir(parents=True)
    results, errors = [], []
    for case in cases:
        line = []
        for mode in modes:
            try:
                passages = client.search(case["question"], WIDE_K, mode)
            except Exception as error:  # one failed question must not lose the others
                errors.append({"id": case["id"], "mode": mode, "error": str(error)})
                print(f'{case["id"]} {mode}: ERRO {error}', file=sys.stderr)
                continue
            result = grade(case, passages, mode)
            results.append(result)
            line.append(f'{mode} ' + ("sem resposta" if case["expect_not_found"]
                                      else f'{result[f"recall@{TOP_K}"]:.0%}'))
        print(f'{case["id"]}: recall top {TOP_K} ' + ", ".join(line))

    with open(out / "results.jsonl", "w", encoding="utf-8") as file:
        for result in results:
            file.write(json.dumps(result, ensure_ascii=False) + "\n")
    if errors:
        (out / "errors.json").write_text(json.dumps(errors, ensure_ascii=False, indent=1), encoding="utf-8")
    complete = [r for r in results if all((r["id"], m) in {(x["id"], x["mode"]) for x in results} for m in modes)]
    (out / "summary.md").write_text(summarize(complete, started), encoding="utf-8")
    print(f"\nResumo: {out / 'summary.md'}" + (f" ({len(errors)} erros)" if errors else ""))


if __name__ == "__main__":
    main()
