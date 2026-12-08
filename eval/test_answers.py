"""Tests of the grading by code and of the summary of Phase B, without calling any API."""

import unittest

from judge import judge_input
from run_answers import check, cost, fact_score, summarize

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
        results = [graded("claude-haiku-5-5", ["covered", "partial"], [], False),
                   graded("claude-haiku-5-5", ["missing"], ["claim"], True),
                   graded("claude-haiku-5-5", ["covered"], [], True, expect_not_found=True),
                   {"id": "q9", "model": "claude-haiku-5-5", "expect_not_found": False, "error": "HTTP 500"}]
        summary = summarize(results, "2026-12-09 10:00", "claude-sonnet-5-5")
        # Facts (0.75 + 0) / 2; one of two without unsupported claims; one wrong refusal
        self.assertIn("| claude-haiku-5-5 | 3 | 38% | 50% | 100% | 1 de 1 | 1 de 2 | 0 | $0.0010 |", summary)
        self.assertIn("Custo do juiz na rodada: $0.0600. 1 perguntas sem nota", summary)
        self.assertIn("- q (claude-haiku-5-5): claim", summary)


if __name__ == "__main__":
    unittest.main()
