"""Compares the sections found by the search with the sections expected by the gold answers."""

PART_MARKER = " (part "


def normalize(section):
    """Removes what changes between chunks of the same section: the part suffix and the ordinal sign."""
    text = (section or "").replace("º", "").replace("°", "").strip()
    marker = text.rfind(PART_MARKER)
    if marker >= 0 and text.endswith(")"):
        text = text[:marker].rstrip()
    return text


def section_matches(expected, found):
    """Tells whether a section found is the expected one or one of its subsections.

    "Art. 10" matches "Art. 10" and "Art. 10 (part 2 of 3)", not "Art. 1" or "Art. 10-A".
    "4.1" matches "4.1.1", "Overview" matches "Overview: Orientações importantes" and
    "Schema: CreateConsent" does not match "Schema: CreateConsentExtensions".
    """
    expected = normalize(expected)
    found = normalize(found)
    if found == expected:
        return True
    if not found.startswith(expected):
        return False
    following = found[len(expected)]
    if following in " :":
        return True
    return following == "." and found[len(expected) + 1:len(expected) + 2].isdigit()


def source_matches(expected, passage):
    """Tells whether a passage found comes from an expected document and section."""
    return passage["document"] == expected["document"] and section_matches(expected["section"], passage["section"])
