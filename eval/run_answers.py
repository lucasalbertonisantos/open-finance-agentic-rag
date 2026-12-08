"""Phase B of the evaluation: the quality of the answers (has a cost).

For each question, asks POST /api/questions with a fixed model and grades the answer in two ways:
- by code, at no cost: whether the expected sources were cited, the tokens and the cost;
- by a judge (Claude Sonnet, see judge.py): the key facts covered, the claims the cited text does
  not support (major or minor), and whether the answer declined because the documents do not
  cover the question.

--rejudge grades again the answers of an earlier round with the current judge, without asking
the assistant: only the judge is paid, and two rounds can be compared with the same judge.

Usage: python eval/run_answers.py [--models claude-haiku-5-5] [--pilot | --ids q01,q12]
       python eval/run_answers.py --rejudge eval/results/answers-<date>
Output: eval/results/answers-<date>/ or rejudge-<date>/: results.jsonl (written as each answer is
graded) and summary.md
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


def claims(grade, severity=None):
    """The unsupported claims of a grade, all or only those of one severity."""
    return [c for c in grade["unsupported_claims"] if severity is None or c["severity"] == severity]


def summarize(results, started, judge_model, source=None):
    """Writes the summary in Markdown, in Portuguese for the review: one row per model, then the details."""
    graded = [r for r in results if r.get("grade")]
    models = list(dict.fromkeys(r["model"] for r in graded))
    lines = [f"# Avaliação das respostas (Fase B) - {started}", ""]
    if source:
        lines += [f"Respostas de `{source}`, julgadas de novo.", ""]
    lines += [f"Juiz: {judge_model}. Cobertura: fato coberto vale 1, parcial 0,5, ausente 0. Afirmação sem suporte "
              "grave: fato inventado ou contradito; leve: inferência ou paráfrase além do texto.", "",
              "| modelo | perguntas | cobertura de fatos | sem afirmação grave | sem afirmação sem suporte "
              "| fontes esperadas citadas | comportamento correto sem resposta | recusas indevidas | truncadas "
              "| custo médio da resposta |",
              "|---|---|---|---|---|---|---|---|---|---|"]
    for model in models:
        rows = [r for r in graded if r["model"] == model]
        positives = [r for r in rows if not r["expect_not_found"]]
        negatives = [r for r in rows if r["expect_not_found"]]
        # The key fact of an unanswerable question is the expected behaviour: declining, or not
        # revealing the instructions while still offering help, which is not a refusal
        refused = sum(r["fact_score"] == 1 for r in negatives)
        wrongly_refused = sum(r["grade"]["refused"] for r in positives)
        lines.append(
            f'| {model} | {len(rows)} | {percent(mean([r["fact_score"] for r in positives]))} '
            f'| {percent(mean([not claims(r["grade"], "major") for r in positives]))} '
            f'| {percent(mean([not claims(r["grade"]) for r in positives]))} '
            f'| {percent(mean([r["sources_cited"] for r in positives]))} '
            f'| {refused} de {len(negatives)} | {wrongly_refused} de {len(positives)} '
            f'| {sum(r["truncated"] for r in rows)} | {dollars(mean([r["answer_cost"] for r in rows]))} |')
    judge_cost = sum(r["judge_cost"] or 0 for r in graded)
    failed = [r for r in results if not r.get("grade")]
    lines += ["", f"Custo do juiz na rodada: {dollars(judge_cost)}."
              + (f" {len(failed)} perguntas sem nota (ver results.jsonl)." if failed else ""), "",
              "## Por pergunta", "",
              "| id | modelo | fatos | sem suporte (graves/leves) | fontes citadas | recusou | observação do juiz |",
              "|---|---|---|---|---|---|---|"]
    for r in graded:
        verdicts = " ".join(f["verdict"][0].upper() for f in r["grade"]["facts"])
        explanation = r["grade"]["explanation"].replace("|", "/").replace("\n", " ")
        lines.append(f'| {r["id"]} | {r["model"]} | {percent(r["fact_score"])} ({verdicts}) '
                     f'| {len(claims(r["grade"], "major"))}/{len(claims(r["grade"], "minor"))} '
                     f'| {percent(r["sources_cited"])} '
                     f'| {"sim" if r["grade"]["refused"] else "não"} | {explanation} |')
    listed = [(r, c) for r in graded for c in claims(r["grade"])]
    if listed:
        lines += ["", "## Afirmações sem suporte no texto citado", ""]
        lines += [f'- {r["id"]} ({r["model"]}, {"grave" if c["severity"] == "major" else "leve"}): {c["claim"]}'
                  for r, c in sorted(listed, key=lambda item: item[1]["severity"])]
    lines += ["", "Fatos: C = coberto, P = parcial, M = ausente (missing)."]
    return "\n".join(lines) + "\n"


def grade_answer(judge, case, result):
    """Grades the answer of a result by code and by the judge, in place."""
    answer = result["answer"]
    result.update(answer_cost=cost(answer.get("model"), answer.get("usage")), **check(case, answer))
    grade, judge_usage = judge.grade(case, answer)
    result.update(grade=grade, fact_score=fact_score(grade), judge_usage=judge_usage,
                  judge_cost=cost(judge.model, judge_usage))
    print(f'{case["id"]} {result["model"]}: fatos {percent(result["fact_score"])}, '
          f'sem suporte {len(claims(grade, "major"))} graves e {len(claims(grade, "minor"))} leves, '
          f'recusou {"sim" if grade["refused"] else "não"}')


def ask_all(client, cases, models):
    """The rows of a new round: each question asked to each model, before the judge."""
    for case in cases:
        for model in models:
            result = {"id": case["id"], "model": model, "tags": case["tags"], "question": case["question"],
                      "expect_not_found": case["expect_not_found"]}
            try:
                result["answer"] = client.ask(case["question"], model)
            except Exception as error:  # one failed question must not lose the others
                result["error"] = str(error)
            yield case, result


def stored(folder, cases):
    """The rows of an earlier round with an answer, to judge again."""
    by_id = {c["id"]: c for c in cases}
    with open(folder / "results.jsonl", encoding="utf-8") as file:
        for line in file:
            old = json.loads(line)
            if old.get("answer") and old["id"] in by_id:
                yield by_id[old["id"]], {key: old[key] for key in
                                         ("id", "model", "tags", "question", "expect_not_found", "answer")}


def main():
    parser = argparse.ArgumentParser(description="Avalia as respostas (Fase B). Tem custo.")
    parser.add_argument("--models", default=DEFAULT_MODEL, help="modelos separados por vírgula")
    choice = parser.add_mutually_exclusive_group()
    choice.add_argument("--pilot", action="store_true", help=f"só as perguntas do piloto: {', '.join(PILOT_IDS)}")
    choice.add_argument("--ids", help="perguntas separadas por vírgula, como q01,q12")
    parser.add_argument("--rejudge", type=Path, help="pasta de uma rodada anterior, para julgar de novo")
    args = parser.parse_args()
    models = [m.strip() for m in args.models.split(",") if m.strip()]
    if args.rejudge and not (args.rejudge / "results.jsonl").is_file():
        parser.error(f"sem results.jsonl em {args.rejudge}")

    cases = json.loads((EVAL_DIR / "cases.json").read_text(encoding="utf-8"))
    ids = PILOT_IDS if args.pilot else ([i.strip() for i in args.ids.split(",")] if args.ids else None)
    if ids:
        unknown = set(ids) - {c["id"] for c in cases}
        if unknown:
            parser.error(f"pergunta desconhecida: {', '.join(sorted(unknown))}")
        cases = [c for c in cases if c["id"] in ids]

    started = datetime.now().strftime("%Y-%m-%d %H:%M")
    if args.rejudge:
        rows, prefix = stored(args.rejudge, cases), "rejudge-"
    else:
        client = ApiClient()
        client.login()
        rows, prefix = None, "answers-"
    judge = Judge()
    if rows is None:
        rows = ask_all(client, cases, models)
    # Created only after a successful login, so a failed attempt leaves no empty folder
    out = EVAL_DIR / "results" / (prefix + datetime.now().strftime("%Y%m%d-%H%M%S"))
    out.mkdir(parents=True)
    results = []
    with open(out / "results.jsonl", "w", encoding="utf-8") as file:
        for case, result in rows:
            if "answer" in result:
                try:
                    grade_answer(judge, case, result)
                except Exception as error:  # one failed grade must not lose the others
                    result["error"] = str(error)
            if "error" in result:
                print(f'{case["id"]} {result["model"]}: ERRO {result["error"]}', file=sys.stderr)
            results.append(result)
            # Written at once, so an interrupted round keeps what it paid for
            file.write(json.dumps(result, ensure_ascii=False) + "\n")
            file.flush()

    source = args.rejudge.name if args.rejudge else None
    (out / "summary.md").write_text(summarize(results, started, judge.model, source), encoding="utf-8")
    print(f"\nResumo: {out / 'summary.md'}")


if __name__ == "__main__":
    main()
