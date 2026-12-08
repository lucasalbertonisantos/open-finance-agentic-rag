"""Tests of the grading by code and of the summary of Phase B, without calling any API."""

import json
import tempfile
import unittest
from pathlib import Path

from judge import judge_input
from run_answers import check, claims, cost, fact_score, stored, summarize

CASE = {
    "id": "q12",
    "tags": ["regulation"],
    "question": "Quais informações sobre as tarifas de contas devem ser compartilhadas?",
    "expected_sources": [{"document": "CIRC_4015", "section": "Art. 3"},
                         {"document": "MANUAL_SCOPE", "section": "3.1"}],
    "key_facts": ["Denominação, fato gerador, valor e sigla.", "A tarifa mensal."],
    "expect_not_found": False,
}

ANSWER = {
    "answer": "Denominação, fato gerador, valor e sigla.",
    "model": "claude-haiku-5-5",
    "truncated": False,
    "citations": [{"document": "CIRC_4015", "section": "Art. 3º (part 1 of 7)", "citedText": "b) tarifas"}],
    "usage": {"inputTokens": 7000, "outputTokens": 1000},
}


def graded(model, facts, unsupported, refused, expect_not_found=False, sources=1.0):
    grade = {"facts": [{"verdict": v, "note": ""} for v in facts], "unsupported_claims": unsupported,
             "refused": refused, "explanation": "ok"}
    return {"id": "q", "model": model, "expect_not_found": expect_not_found, "grade": grade,
            "fact_score": fact_score(grade), "sources_cited": None if expect_not_found else sources,
            "truncated": False, "answer_cost": 0.001, "judge_cost": 0.02}


class CheckTest(unittest.TestCase):

    def test_counts_the_expected_sources_cited(self):
        result = check(CASE, ANSWER)
        self.assertEqual(result["sources_cited"], 0.5)
        self.assertEqual(result["citations"], 1)
        self.assertFalse(result["truncated"])

    def test_has_no_source_share_without_expected_sources(self):
        self.assertIsNone(check({**CASE, "expected_sources": []}, ANSWER)["sources_cited"])


class CostTest(unittest.TestCase):

    def test_prices_the_tokens_by_model(self):
        self.assertAlmostEqual(cost("claude-haiku-5-5", ANSWER["usage"]), 0.0012)
        self.assertAlmostEqual(cost("claude-sonnet-5-5", ANSWER["usage"]), 0.024)

    def test_has_no_cost_without_usage_or_price(self):
        self.assertIsNone(cost("claude-haiku-5-5", None))
        self.assertIsNone(cost("other-model", ANSWER["usage"]))


class FactScoreTest(unittest.TestCase):

    def test_counts_partial_facts_as_half(self):
        self.assertEqual(fact_score({"facts": [{"verdict": "covered"}, {"verdict": "partial"},
                                               {"verdict": "missing"}, {"verdict": "covered"}]}), 0.625)


class JudgeInputTest(unittest.TestCase):

    def test_puts_each_part_in_its_tag(self):
        text = judge_input(CASE, ANSWER)
        self.assertIn("<key_facts>\n1. Denominação, fato gerador, valor e sigla.\n2. A tarifa mensal.\n</key_facts>",
                      text)
        self.assertIn('<citation document="CIRC_4015" section="Art. 3º (part 1 of 7)">\nb) tarifas\n</citation>',
                      text)

    def test_says_when_there_is_no_citation(self):
        self.assertIn("<citations>\n(none)\n</citations>", judge_input(CASE, {**ANSWER, "citations": []}))


class SummarizeTest(unittest.TestCase):

    def test_separates_the_answerable_and_the_unanswerable_questions(self):
        minor = {"claim": "inferência", "severity": "minor"}
        major = {"claim": "inventado", "severity": "major"}
        results = [graded("claude-haiku-5-5", ["covered", "partial"], [minor], False),
                   graded("claude-haiku-5-5", ["missing"], [major], True),
                   graded("claude-haiku-5-5", ["covered"], [], True, expect_not_found=True),
                   {"id": "q9", "model": "claude-haiku-5-5", "expect_not_found": False, "error": "HTTP 500"}]
        summary = summarize(results, "2026-12-09 10:00", "claude-sonnet-5-5")
        # Facts (0.75 + 0) / 2; one of two without major claims, none without any; one wrong refusal
        self.assertIn("| claude-haiku-5-5 | 3 | 38% | 50% | 0% | 100% | 1 de 1 | 1 de 2 | 0 | $0.0010 |", summary)
        self.assertIn("Custo do juiz na rodada: $0.0600. 1 perguntas sem nota", summary)
        # Major claims first
        self.assertIn("- q (claude-haiku-5-5, grave): inventado\n- q (claude-haiku-5-5, leve): inferência", summary)
        self.assertIn("| q | claude-haiku-5-5 | 75% (C P) | 0/1 |", summary)

    def test_names_the_round_judged_again(self):
        summary = summarize([], "2026-12-09 10:00", "claude-sonnet-5-5", "answers-20261208-211243")
        self.assertIn("Respostas de `answers-20261208-211243`, julgadas de novo.", summary)


class ClaimsTest(unittest.TestCase):

    def test_filters_the_claims_by_severity(self):
        grade = {"unsupported_claims": [{"claim": "a", "severity": "major"}, {"claim": "b", "severity": "minor"}]}
        self.assertEqual([c["claim"] for c in claims(grade)], ["a", "b"])
        self.assertEqual([c["claim"] for c in claims(grade, "minor")], ["b"])


class StoredTest(unittest.TestCase):

    def test_reads_the_answers_of_an_earlier_round_without_the_old_grade(self):
        rows = [{**graded("claude-haiku-5-5", ["covered"], [], False), "id": "q12", "tags": [], "question": "?",
                 "answer": ANSWER},
                {"id": "q01", "model": "claude-haiku-5-5", "error": "HTTP 500"},
                {"id": "q99", "model": "claude-haiku-5-5", "answer": ANSWER}]
        with tempfile.TemporaryDirectory() as folder:
            (Path(folder) / "results.jsonl").write_text("\n".join(json.dumps(r) for r in rows) + "\n",
                                                        encoding="utf-8")
            found = list(stored(Path(folder), [CASE]))
        self.assertEqual(len(found), 1)
        case, result = found[0]
        self.assertEqual(case["id"], "q12")
        self.assertEqual(result["answer"], ANSWER)
        self.assertNotIn("grade", result)


if __name__ == "__main__":
    unittest.main()
