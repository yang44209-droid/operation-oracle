#!/usr/bin/env python3
"""Operation Oracle: Fortune Seed Data Validator

Validates src/main/resources/db/02_seed_fortunes.sql against the
EE5805 TBL 2 data specification.

Usage:
    python tools/validate_fortune_seed.py [path/to/seed.sql]
"""

import re
import sys


# ── character-class constants ──────────────────────────────────────────
_REPLACEMENT_CHAR = "�"   # �
_NUL = "\x00"
# Control chars except common whitespace: tab, lf, cr
_ALLOWED_CONTROL = {"\t", "\n", "\r"}
_DANGEROUS = re.compile(
    r"\b(DROP\s+TABLE|TRUNCATE\s+TABLE|DELETE\s+FROM\s+(?!.*WHERE))\b",
    re.IGNORECASE,
)


def _control_chars(text: str) -> list:
    """Return list of disallowed control characters found in *text*."""
    bad = []
    for i, ch in enumerate(text):
        cp = ord(ch)
        if cp < 0x20 and ch not in _ALLOWED_CONTROL:
            bad.append(f"U+{cp:04X} at position {i}")
    return bad


def parse_fortunes(path: str) -> list[dict]:
    """Parse the seed SQL file and return a list of fortune dicts.

    Each dict has keys: fortune_id (int), fortune_category (str), poem (str).

    Raises SystemExit on any parse failure.
    """
    try:
        with open(path, "r", encoding="utf-8", errors="strict") as fh:
            text = fh.read()
    except UnicodeDecodeError as exc:
        sys.exit(f"ENCODING ERROR: file is not valid UTF-8 — {exc}")
    except OSError as exc:
        sys.exit(f"FILE ERROR: cannot read {path} — {exc}")

    # Safety: check for dangerous DDL / unqualified DML
    if _DANGEROUS.search(text):
        sys.exit(
            "SAFETY ERROR: file contains DROP TABLE, TRUNCATE TABLE, "
            "or unconditional DELETE FROM"
        )

    # Extract the VALUES block — look for the INSERT statement
    # Match from INSERT INTO fortunes ... VALUES through to ON DUPLICATE or COMMIT
    # We use a simple approach: find the parenthesised tuples between VALUES and the
    # ON DUPLICATE / COMMIT clause.

    # Locate the INSERT … VALUES boundary
    values_match = re.search(r"\bVALUES\s*\n", text, re.IGNORECASE)
    if not values_match:
        sys.exit("PARSE ERROR: cannot locate VALUES clause in INSERT statement")

    block_start = values_match.end()
    # Everything from VALUES to ON DUPLICATE KEY or COMMIT
    tail_match = re.search(
        r"\bON\s+DUPLICATE\s+KEY\s+UPDATE\b|\bCOMMIT\b",
        text[block_start:],
        re.IGNORECASE,
    )
    if tail_match:
        block_end = block_start + tail_match.start()
    else:
        sys.exit("PARSE ERROR: cannot locate ON DUPLICATE KEY UPDATE or COMMIT clause")

    values_block = text[block_start:block_end]

    # Each row looks like:  (N, 'category', 'poem...'),
    # The poem may contain escaped single quotes '' or backslash sequences.
    # Strategy: use a regex to extract each parenthesised tuple, then parse fields.

    # Find every parenthesised group that starts with a digit
    row_pattern = re.compile(
        r"\(\s*(\d+)\s*,\s*'(good|medium|bad)'\s*,\s*'((?:[^'\\]|\\.|'')*)'\s*\)",
        re.IGNORECASE,
    )

    rows = []
    for match in row_pattern.finditer(values_block):
        raw_id = match.group(1)
        category = match.group(2).lower()
        poem_raw = match.group(3)
        # Unescape SQL string escapes: '' → '
        poem = poem_raw.replace("''", "'")
        # Handle other MySQL backslash escapes if present
        poem = poem.replace("\\n", "\n").replace("\\t", "\t").replace("\\\\", "\\")
        try:
            fortune_id = int(raw_id)
        except ValueError:
            sys.exit(f"PARSE ERROR: invalid fortune_id '{raw_id}'")
        rows.append(
            {
                "fortune_id": fortune_id,
                "fortune_category": category,
                "poem": poem,
            }
        )

    if not rows:
        sys.exit("PARSE ERROR: no fortune records found — check SQL syntax")

    return rows


def validate(rows: list[dict]) -> list[str]:
    """Run all validations.  Returns list of error messages (empty = pass)."""
    errors: list[str] = []

    # 1. Total 96
    if len(rows) != 96:
        errors.append(f"COUNT ERROR: expected 96 rows, got {len(rows)}")

    # 2. IDs complete 1..96
    ids = sorted(r["fortune_id"] for r in rows)
    expected = list(range(1, 97))
    if ids != expected:
        missing = sorted(set(expected) - set(ids))
        extra = sorted(set(ids) - set(expected))
        if missing:
            errors.append(f"ID GAP: missing ids {missing}")
        if extra:
            errors.append(f"ID EXCESS: ids outside 1..96 {extra}")

    # 3. No duplicate IDs
    if len(ids) != len(set(ids)):
        seen: set[int] = set()
        dupes: set[int] = set()
        for rid in ids:
            if rid in seen:
                dupes.add(rid)
            seen.add(rid)
        errors.append(f"DUPLICATE ID: {sorted(dupes)}")

    # 4. Categories only good/medium/bad
    valid_cats = {"good", "medium", "bad"}
    for r in rows:
        if r["fortune_category"] not in valid_cats:
            errors.append(
                f"CATEGORY ERROR: id={r['fortune_id']} "
                f"has invalid category '{r['fortune_category']}'"
            )

    # 5. Category counts 28/40/28
    cats: dict[str, int] = {}
    for r in rows:
        cats[r["fortune_category"]] = cats.get(r["fortune_category"], 0) + 1
    if cats.get("good") != 28:
        errors.append(f"COUNT ERROR: good={cats.get('good', 0)}, expected 28")
    if cats.get("medium") != 40:
        errors.append(f"COUNT ERROR: medium={cats.get('medium', 0)}, expected 40")
    if cats.get("bad") != 28:
        errors.append(f"COUNT ERROR: bad={cats.get('bad', 0)}, expected 28")

    # 6. Poem non-empty
    for r in rows:
        if not r["poem"] or not r["poem"].strip():
            errors.append(f"EMPTY POEM: id={r['fortune_id']}")

    # 7. No replacement character �
    for r in rows:
        if _REPLACEMENT_CHAR in r["poem"]:
            idx = r["poem"].index(_REPLACEMENT_CHAR)
            errors.append(
                f"REPLACEMENT CHAR: id={r['fortune_id']} "
                f"contains U+FFFD at position {idx}"
            )

    # 8. No NUL
    for r in rows:
        if _NUL in r["poem"]:
            idx = r["poem"].index(_NUL)
            errors.append(
                f"NUL ERROR: id={r['fortune_id']} "
                f"contains NUL at position {idx}"
            )

    # 9. No abnormal control characters
    for r in rows:
        bad = _control_chars(r["poem"])
        if bad:
            errors.append(
                f"CONTROL CHAR: id={r['fortune_id']} — {', '.join(bad)}"
            )

    return errors


def main() -> None:
    path = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/db/02_seed_fortunes.sql"

    rows = parse_fortunes(path)
    errors = validate(rows)

    if errors:
        for err in errors:
            print(f"FAIL: {err}", file=sys.stderr)
        sys.exit(1)

    # Success output
    cats: dict[str, int] = {}
    for r in rows:
        cats[r["fortune_category"]] = cats.get(r["fortune_category"], 0) + 1
    ids = sorted(r["fortune_id"] for r in rows)

    print("FORTUNE_SEED_VALID")
    print(f"rows={len(rows)}")
    print(f"ids={ids[0]}..{ids[-1]}")
    print(f"good={cats.get('good', 0)}")
    print(f"medium={cats.get('medium', 0)}")
    print(f"bad={cats.get('bad', 0)}")
    print("encoding=utf-8")


if __name__ == "__main__":
    main()
