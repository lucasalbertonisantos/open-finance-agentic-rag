"""Tests of the comparison of sections. Run with: python -m unittest discover eval"""

import unittest

from sections import normalize, section_matches, source_matches


class SectionsTest(unittest.TestCase):

    def test_removes_the_part_and_the_ordinal_sign(self):
        self.assertEqual(normalize("Schema: CreateConsent (part 3 of 3)"), "Schema: CreateConsent")
        self.assertEqual(normalize("Art. 9º"), "Art. 9")
        self.assertEqual(normalize(None), "")

    def test_matches_the_same_section_and_its_subsections(self):
        self.assertTrue(section_matches("Art. 10", "Art. 10 (part 2 of 3)"))
        self.assertTrue(section_matches("Art. 9", "Art. 9º"))
        self.assertTrue(section_matches("4.1", "4.1.1"))
        self.assertTrue(section_matches("4.1.1", "4.1.1 VIII"))
        self.assertTrue(section_matches("Overview", "Overview: Orientações importantes (part 11 of 11)"))

    def test_does_not_match_other_sections(self):
        self.assertFalse(section_matches("Art. 1", "Art. 10"))
        self.assertFalse(section_matches("Art. 15", "Art. 15-A"))
        self.assertFalse(section_matches("4.1", "4.10"))
        self.assertFalse(section_matches("Schema: CreateConsent", "Schema: CreateConsentExtensions"))
        self.assertFalse(section_matches("GET /accounts/{accountId}/balances",
                                         "GET /accounts/{accountId}/balances-x"))
        self.assertFalse(section_matches("Art. 10", None))

    def test_needs_the_same_document(self):
        expected = {"document": "RES_CONJ_1", "section": "Art. 10"}
        self.assertTrue(source_matches(expected, {"document": "RES_CONJ_1", "section": "Art. 10"}))
        self.assertFalse(source_matches(expected, {"document": "RES_BCB_32", "section": "Art. 10"}))


if __name__ == "__main__":
    unittest.main()
