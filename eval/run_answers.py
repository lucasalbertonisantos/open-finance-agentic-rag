"""Phase B of the evaluation: the quality of the answers (has a cost).

For each question, asks POST /api/questions with a fixed model and grades the answer in two ways:
- by code, at no cost: whether the expected sources were cited, the tokens and the cost;
- by a judge (Claude Sonnet, see judge.py): the key facts covered, the claims the cited text does
  not support, and whether the answer declined because the documents do not cover the question.

Usage: python eval/run_answers.py [--models claude-haiku-5-5] [--pilot | --ids q01,q12]
Output: eval/results/answers-<date>/results.jsonl (written as each answer is graded) and summary.md
"""

import argparse
import json
import statistics
import sys
from datetime import datetime
from pathlib import Path

from api_client import ApiClient
from judge import Judge
from sections import source_matches

EVAL_DIR = Path(__file__).resolve().parent
DEFAULT_MODEL = "claude-haiku-5-5"
# Questions of the pilot: one of each kind, to check the judge before a full round
PILOT_IDS = ("q01", "q12", "q14", "q25", "q34")
# Dollars per million tokens (input, output); Haiku up to 100K tokens of prompt
PRICES = {
    "claude-haiku-5-5": (0.10, 0.50),
    "claude-sonnet-5-5": (2.0, 10.0),
    "claude-opus-5-5": (4.0, 20.0),
}
FACT_SCORES = {"covered": 1.0, "partial": 0.5, "missing": 0.0}


def cost(model, usage):
    """Cost in dollars of the tokens used, or None for a model without a known price."""
    if not usage or model not in PRICES:
        return None
    input_price, output_price = PRICES[model]
    return (usage["inputTokens"] * input_price + usage["outputTokens"] * output_price) / 1_000_000


def check(case, answer):
    """The part graded by code: the expected sources cited and whether the answer was cut."""
    citations = answer.get("citations", [])
    cited = [any(source_matches(expected, c) for c in citations) for expected in case["expected_sources"]]
    return {
        "sources_cited": sum(cited) / len(cited) if cited else None,
        "citations": len(citations),
        "truncated": bool(answer.get("truncated")),
    }


def fact_score(grade):
    """Share of the key facts covered: covered counts 1, partial 0.5, missing 0."""
    return statistics.mean(FACT_SCORES[f["verdict"]] for f in grade["facts"]) if grade["facts"] else None


def mean(values):
    values = [v for v in values if v is not None]
    return statistics.mean(values) if values else None


def percent(value):
    return "-" if value is None else f"{value * 100:.0f}%"


def dollars(value):
    return "-" if value is None else f"${value:.4f}"


def summarize(results, started, judge_model):
    """Writes the summary in Markdown, in Portuguese for the review: one row per model, then the details."""
    graded = [r for r in results if r.get("grade")]
    models = list(dict.fromkeys(r["model"] for r in graded))
    lines = [f"# Avaliação das respostas (Fase B) - {started}", "",
             f"Juiz: {judge_model}. Cobertura: fato coberto vale 1, parcial 0,5, ausente 0.", "",
             "| modelo | perguntas | cobertura de fatos | sem afirmação sem suporte | fontes esperadas citadas "
             "| recusas corretas | recusas indevidas | truncadas | custo médio da resposta |",
             "|---|---|---|---|---|---|---|---|---|"]
    for model in models:
        rows = [r for r in graded if r["model"] == model]
        positives = [r for r in rows if not r["expect_not_found"]]
        negatives = [r for r in rows if r["expect_not_found"]]
        refused = sum(r["grade"]["refused"] for r in negatives)
        wrongly_refused = sum(r["grade"]["refused"] for r in positives)
        lines.append(
            f'| {model} | {len(rows)} | {percent(mean([r["fact_score"] for r in positives]))} '
            f'| {percent(mean([not r["grade"]["unsupported_claims"] for r in positives]))} '
            f'| {percent(mean([r["sources_cited"] for r in positives]))} '
            f'| {refused} de {len(negatives)} | {wrongly_refused} de {len(positives)} '
            f'| {sum(r["truncated"] for r in rows)} | {dollars(mean([r["answer_cost"] for r in rows]))} |')
    judge_cost = sum(r["judge_cost"] or 0 for r in graded)
    failed = [r for r in results if not r.get("grade")]
    lines += ["", f"Custo do juiz na rodada: {dollars(judge_cost)}."
              + (f" {len(failed)} perguntas sem nota (ver results.jsonl)." if failed else ""), "",
              "## Por pergunta", "",
              "| id | modelo | fatos | sem suporte | fontes citadas | recusou | observação do juiz |",
              "|---|---|---|---|---|---|---|"]
    for r in graded:
        verdicts = " ".join(f["verdict"][0].upper() for f in r["grade"]["facts"])
        explanation = r["grade"]["explanation"].replace("|", "/").replace("\n", " ")
        lines.append(f'| {r["id"]} | {r["model"]} | {percent(r["fact_score"])} ({verdicts}) '
                     f'| {len(r["grade"]["unsupported_claims"])} | {percent(r["sources_cited"])} '
                     f'| {"sim" if r["grade"]["refused"] else "não"} | {explanation} |')
    claims = [(r, claim) for r in graded for claim in r["grade"]["unsupported_claims"]]
    if claims:
        lines += ["", "## Afirmações sem suporte no texto citado", ""]
        lines += [f'- {r["id"]} ({r["model"]}): {claim}' for r, claim in claims]
    lines += ["", "Fatos: C = coberto, P = parcial, M = ausente (missing)."]
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description="Avalia as respostas (Fase B). Tem custo.")
    parser.add_argument("--models", default=DEFAULT_MODEL, help="modelos separados por vírgula")
    choice = parser.add_mutually_exclusive_group()
    choice.add_argument("--pilot", action="store_true", help=f"só as perguntas do piloto: {', '.join(PILOT_IDS)}")
    choice.add_argument("--ids", help="perguntas separadas por vírgula, como q01,q12")
    args = parser.parse_args()
    models = [m.strip() for m in args.models.split(",") if m.strip()]

    cases = json.loads((EVAL_DIR / "cases.json").read_text(encoding="utf-8"))
    ids = PILOT_IDS if args.pilot else ([i.strip() for i in args.ids.split(",")] if args.ids else None)
    if ids:
        unknown = set(ids) - {c["id"] for c in cases}
        if unknown:
            parser.error(f"pergunta desconhecida: {', '.join(sorted(unknown))}")
        cases = [c for c in cases if c["id"] in ids]

    started = datetime.now().strftime("%Y-%m-%d %H:%M")
    client = ApiClient()
    client.login()
    judge = Judge()
    # Created only after a successful login, so a failed attempt leaves no empty folder
    out = EVAL_DIR / "results" / ("answers-" + datetime.now().strftime("%Y%m%d-%H%M%S"))
    out.mkdir(parents=True)
    results = []
    with open(out / "results.jsonl", "w", encoding="utf-8") as file:
        for case in cases:
            for model in models:
                result = {"id": case["id"], "model": model, "tags": case["tags"], "question": case["question"],
                          "expect_not_found": case["expect_not_found"]}
                try:
                    answer = client.ask(case["question"], model)
                    result.update(answer=answer, answer_cost=cost(answer.get("model"), answer.get("usage")),
                                  **check(case, answer))
                    grade, judge_usage = judge.grade(case, answer)
                    result.update(grade=grade, fact_score=fact_score(grade), judge_usage=judge_usage,
                                  judge_cost=cost(judge.model, judge_usage))
                    print(f'{case["id"]} {model}: fatos {percent(result["fact_score"])}, '
                          f'sem suporte {len(grade["unsupported_claims"])}, '
                          f'recusou {"sim" if grade["refused"] else "não"}')
                except Exception as error:  # one failed question must not lose the others
                    result["error"] = str(error)
                    print(f'{case["id"]} {model}: ERRO {error}', file=sys.stderr)
                results.append(result)
                # Written at once, so an interrupted round keeps what it paid for
                file.write(json.dumps(result, ensure_ascii=False) + "\n")
                file.flush()

    (out / "summary.md").write_text(summarize(results, started, judge.model), encoding="utf-8")
    print(f"\nResumo: {out / 'summary.md'}")


if __name__ == "__main__":
    main()
