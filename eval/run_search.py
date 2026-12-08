"""Phase A of the evaluation: the quality of the search, without calling the model (no cost).

For each question and each search variant, asks the API for the passages and checks whether the
expected documents and sections are among them, at the number of passages the model receives (8)
and at a larger number (20), to tell whether only raising it would help.

The variants are the vector search, the hybrid search with the server settings, the first hybrid
search (every word, full weight, no length compensation) and a grid of hybrid settings: weight of
the keyword list, largest share of passages a searched word may appear in, and length
compensation. The settings are sent with each request, so the grid needs no deploy.

Usage: python eval/run_search.py [--set full|basic]
Output: eval/results/search-<date>/results.jsonl and summary.md
"""

import argparse
import itertools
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
VECTOR = "VECTOR"
CONFIGURED = "HYBRID"
GRID_WEIGHTS = (0.3, 0.5, 1.0)
GRID_FREQUENCIES = (0.05, 0.1, 0.2)
GRID_NORMALIZATIONS = (0, 1)


def variants(chosen_set):
    """The search variants: name, mode and the hybrid settings sent with the request."""
    found = [{"name": VECTOR, "mode": "VECTOR", "tuning": {}},
             {"name": CONFIGURED, "mode": "HYBRID", "tuning": {}}]
    if chosen_set == "basic":
        return found
    found.append({"name": "HYBRID inicial", "mode": "HYBRID",
                  "tuning": tuning(1.0, 1.0, 0)})
    for weight, frequency, normalization in itertools.product(GRID_WEIGHTS, GRID_FREQUENCIES,
                                                              GRID_NORMALIZATIONS):
        found.append({"name": f"peso {weight} freq {frequency} norm {normalization}", "mode": "HYBRID",
                      "tuning": tuning(weight, frequency, normalization)})
    return found


def tuning(weight, frequency, normalization):
    return {"keywordWeight": weight, "maxTermFrequency": frequency, "keywordNormalization": normalization}


def grade(case, passages, variant):
    """Measures one question in one variant: which expected sources came, in which rank, and the similarities."""
    result = {
        "id": case["id"],
        "variant": variant,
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


def reciprocal_rank(result):
    """1 / rank of the first expected source, or 0 when it is not in the top 8."""
    rank = result["first_rank"]
    return 1 / rank if rank and rank <= TOP_K else 0


def metrics(positives):
    """The metrics of one variant over the questions with gold sources."""
    return {
        "mrr": mean([reciprocal_rank(r) for r in positives]),
        "recall_top": mean([r[f"recall@{TOP_K}"] for r in positives]),
        "recall_wide": mean([r[f"recall@{WIDE_K}"] for r in positives]),
        "documents_top": mean([r[f"document_recall@{TOP_K}"] for r in positives]),
        "all_top": mean([r[f"recall@{TOP_K}"] == 1 for r in positives]),
    }


def summarize(results, names, started):
    """Writes the summary in Markdown, in Portuguese for the review: one row per variant, then the details."""
    names = [n for n in names if any(r["variant"] == n for r in results)]
    positives = {n: [r for r in results if r["variant"] == n and not r["expect_not_found"]] for n in names}
    negatives = {n: [r for r in results if r["variant"] == n and r["expect_not_found"]] for n in names}
    scores = {n: metrics(positives[n]) for n in names}
    ranking = sorted(names, key=lambda n: (scores[n]["mrr"], scores[n]["recall_top"]), reverse=True)
    best = next((n for n in ranking if n != VECTOR), ranking[0])
    first = names[0]

    lines = [f"# Avaliação da busca (Fase A) - {started}", "",
             f"{len(positives[first])} perguntas com gabarito, {len(negatives[first])} sem resposta nos documentos.",
             f"Top {TOP_K} é o que o modelo recebe. Variantes da melhor para a pior por MRR@{TOP_K}.", "",
             f"| variante | MRR@{TOP_K} | fontes top {TOP_K} | fontes top {WIDE_K} | documentos top {TOP_K} "
             f"| todas as fontes top {TOP_K} |",
             "|---|---|---|---|---|---|"]
    for n in ranking:
        s = scores[n]
        label = f"**{n}**" if n in (VECTOR, CONFIGURED) else n
        lines.append(f'| {label} | {s["mrr"]:.2f} | {percent(s["recall_top"])} | {percent(s["recall_wide"])} '
                     f'| {percent(s["documents_top"])} | {percent(s["all_top"])} |')

    compared = [n for n in dict.fromkeys((VECTOR, CONFIGURED, best)) if n in names]
    lines += ["", f"Detalhes: {', '.join(compared)} (a melhor variante híbrida é {best}).", "",
              "## Maior similaridade entre os trechos", "",
              "| variante | grupo | mínima | média | máxima |", "|---|---|---|---|---|"]
    for n in compared:
        for label, group in (("com resposta", positives[n]), ("sem resposta", negatives[n])):
            values = [r["best_similarity"] for r in group if r["best_similarity"] is not None]
            if values:
                lines.append(f"| {n} | {label} | {min(values):.4f} | {mean(values):.4f} | {max(values):.4f} |")

    tags = sorted({t for r in positives[first] for t in r["tags"]})
    lines += ["", f"## Recall de fontes por categoria (top {TOP_K})", "",
              "| categoria | perguntas | " + " | ".join(compared) + " |", "|---|---|" + "---|" * len(compared)]
    for tag in tags:
        cells = " | ".join(percent(mean([r[f"recall@{TOP_K}"] for r in positives[n] if tag in r["tags"]]))
                           for n in compared)
        count = len([r for r in positives[first] if tag in r["tags"]])
        lines.append(f"| {tag} | {count} | {cells} |")

    lines += ["", "## Por pergunta", "",
              f"Posição de cada fonte esperada ({' → '.join(compared)}); - = fora do top {WIDE_K}.", "",
              "| id | " + " | ".join(f"{n} top {TOP_K}" for n in compared) + " | fontes |",
              "|---|" + "---|" * len(compared) + "---|"]
    index = {(r["id"], r["variant"]): r for r in results}
    for r in positives[first]:
        recalls = " | ".join(percent(index[(r["id"], n)][f"recall@{TOP_K}"]) for n in compared)
        sources = []
        for position, source in enumerate(r["sources"]):
            ranks = " → ".join(str(index[(r["id"], n)]["sources"][position]["rank"] or "-") for n in compared)
            sources.append(f'{source["document"]} {source["section"]}: {ranks}')
        lines.append(f'| {r["id"]} | {recalls} | {"; ".join(sources)} |')
    for r in negatives[first]:
        similarities = " | ".join(f'{index[(r["id"], n)]["best_similarity"]:.4f}' for n in compared)
        lines.append(f'| {r["id"]} | {similarities} | sem resposta (maior similaridade) |')
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description="Avalia a busca de trechos (Fase A).")
    parser.add_argument("--set", choices=("full", "basic"), default="full",
                        help="full: vetor, híbrida e a grade de ajustes; basic: só vetor e híbrida do servidor")
    chosen = variants(parser.parse_args().set)

    cases = json.loads((EVAL_DIR / "cases.json").read_text(encoding="utf-8"))
    started = datetime.now().strftime("%Y-%m-%d %H:%M")
    client = ApiClient()
    client.login()
    # Created only after a successful login, so a failed attempt leaves no empty folder
    out = EVAL_DIR / "results" / ("search-" + datetime.now().strftime("%Y%m%d-%H%M%S"))
    out.mkdir(parents=True)
    results, errors = [], []
    for case in cases:
        failed = 0
        for variant in chosen:
            try:
                passages = client.search(case["question"], WIDE_K, variant["mode"], variant["tuning"])
            except Exception as error:  # one failed question must not lose the others
                errors.append({"id": case["id"], "variant": variant["name"], "error": str(error)})
                print(f'{case["id"]} {variant["name"]}: ERRO {error}', file=sys.stderr)
                failed += 1
                continue
            results.append(grade(case, passages, variant["name"]))
        print(f'{case["id"]}: {len(chosen) - failed} variantes')

    with open(out / "results.jsonl", "w", encoding="utf-8") as file:
        for result in results:
            file.write(json.dumps(result, ensure_ascii=False) + "\n")
    if errors:
        (out / "errors.json").write_text(json.dumps(errors, ensure_ascii=False, indent=1), encoding="utf-8")
    # Only the questions answered in every variant, so the variants are compared on the same questions
    done = {(r["id"], r["variant"]) for r in results}
    names = [v["name"] for v in chosen]
    complete = [r for r in results if all((r["id"], n) in done for n in names)]
    (out / "summary.md").write_text(summarize(complete, names, started), encoding="utf-8")
    print(f"\nResumo: {out / 'summary.md'}" + (f" ({len(errors)} erros)" if errors else ""))


if __name__ == "__main__":
    main()
