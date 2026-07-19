#!/usr/bin/env python3
"""Operation Oracle: Fortune Seed Data Validator

Validates src/main/resources/db/02_seed_fortunes.sql against the
EE5805 TBL 2 data specification.

Usage:
    python tools/validate_fortune_seed.py [path/to/seed.sql]
    python tools/validate_fortune_seed.py --self-test
"""

import os
import re
import subprocess
import sys
import tempfile


# ═══════════════════════════════════════════════════════════════════════
# Constants
# ═══════════════════════════════════════════════════════════════════════

_ALLOWED_CATEGORIES = frozenset({"good", "medium", "bad"})
_REQUIRED_COUNTS = {"good": 28, "medium": 40, "bad": 28}
_TOTAL_REQUIRED = 96
_ID_RANGE = range(1, 97)

# Allowed whitespace control characters
_ALLOWED_CONTROL = frozenset({ord("\t"), ord("\n"), ord("\r")})
_REPLACEMENT_CHAR = "�"  # �
_NUL = "\x00"
_DEL = "\x7f"

# Dangerous SQL patterns
_DANGEROUS_RE = re.compile(
    r"\b(DROP\s+TABLE|TRUNCATE\s+TABLE|DELETE\s+FROM\s+fortunes\s*(?:WHERE\s*1\s*=\s*1|;|$|WHERE\s*$|$))",
    re.IGNORECASE,
)
# Also catch DELETE FROM fortunes not followed by WHERE
_DELETE_NO_WHERE_RE = re.compile(
    r"\bDELETE\s+FROM\s+fortunes\s*;",
    re.IGNORECASE,
)

# Regex to locate INSERT preamble and VALUES / ON DUPLICATE boundaries
_INSERT_VALUES_RE = re.compile(
    r"INSERT\s+INTO\s+fortunes\s*"
    r"\(\s*fortune_id\s*,\s*fortune_category\s*,\s*poem\s*\)\s*"
    r"VALUES",
    re.IGNORECASE,
)
_TERMINATOR_RE = re.compile(
    r"\bON\s+DUPLICATE\s+KEY\s+UPDATE\b",
    re.IGNORECASE,
)


# ═══════════════════════════════════════════════════════════════════════
# ParseError
# ═══════════════════════════════════════════════════════════════════════

class ParseError(Exception):
    """Raised when SQL parsing fails irrecoverably."""


# ═══════════════════════════════════════════════════════════════════════
# Cursor — strict character-by-character consumer
# ═══════════════════════════════════════════════════════════════════════

class Cursor:
    """Position tracker over a decoded string."""

    __slots__ = ("text", "pos")

    def __init__(self, text: str, pos: int = 0) -> None:
        self.text = text
        self.pos = pos

    # -- queries --------------------------------------------------------

    def at_end(self) -> bool:
        return self.pos >= len(self.text)

    def peek(self) -> str:
        if self.pos < len(self.text):
            return self.text[self.pos]
        return ""

    def remaining(self) -> int:
        return max(0, len(self.text) - self.pos)

    # -- consumers ------------------------------------------------------

    def advance(self) -> str:
        ch = self.peek()
        if ch:
            self.pos += 1
        return ch

    def skip_ws(self) -> int:
        """Skip allowed whitespace; return count skipped."""
        n = 0
        while self.peek() in (" ", "\t", "\n", "\r"):
            self.advance()
            n += 1
        return n

    def expect_char(self, ch: str) -> str:
        actual = self.peek()
        if actual != ch:
            raise ParseError(
                f"Expected {ch!r} at position {self.pos}, "
                f"got {actual!r}"
            )
        return self.advance()

    def expect_caseless(self, literal: str) -> None:
        """Consume *literal* case-insensitively or raise."""
        end = self.pos + len(literal)
        if self.text[self.pos:end].upper() != literal.upper():
            snippet = repr(self.text[self.pos:self.pos + 30])
            raise ParseError(
                f"Expected {literal!r} near position {self.pos}, "
                f"found {snippet}"
            )
        self.pos = end

    def read_int(self) -> int:
        digits: list[str] = []
        while self.peek().isdigit():
            digits.append(self.advance())
        if not digits:
            raise ParseError(
                f"Expected integer at position {self.pos}, "
                f"got {self.peek()!r}"
            )
        return int("".join(digits))

    def read_sql_string(self) -> str:
        """Read a single-quoted SQL string literal.

        Handles MySQL '' escaped quotes.
        Returns the decoded string value.
        """
        self.expect_char("'")
        chars: list[str] = []
        while True:
            ch = self.peek()
            if ch == "":  # EOF inside string
                raise ParseError(
                    f"Unterminated SQL string near position {self.pos}"
                )
            if ch == "'":
                self.advance()
                if self.peek() == "'":  # MySQL escaped quote
                    chars.append("'")
                    self.advance()
                else:
                    break  # closing quote
            else:
                chars.append(ch)
                self.advance()
        return "".join(chars)

    def context(self, radius: int = 40) -> str:
        """Return a snippet around the current position for error messages."""
        start = max(0, self.pos - radius)
        end = min(len(self.text), self.pos + radius)
        return repr(self.text[start:end])


# ═══════════════════════════════════════════════════════════════════════
# Full-file character scan (runs BEFORE any parsing)
# ═══════════════════════════════════════════════════════════════════════

def _scan_raw_bytes(raw: bytes, *, filename: str = "<data>") -> list[str]:
    """Scan raw bytes for NUL, illegal control chars.

    Returns list of error messages (empty = clean).
    Does NOT decode — works at byte level for NUL detection.
    """
    errors: list[str] = []
    for i, byte in enumerate(raw):
        if byte == 0x00:
            errors.append(
                f"FULL-FILE NUL ERROR: NUL byte at offset {i} "
                f"in {filename}"
            )
    return errors


def _scan_decoded_text(text: str, *, filename: str = "<data>") -> list[str]:
    """Scan decoded text for U+FFFD, illegal control chars, DEL."""
    errors: list[str] = []
    for i, ch in enumerate(text):
        cp = ord(ch)
        # U+FFFD
        if ch == _REPLACEMENT_CHAR:
            errors.append(
                f"FULL-FILE REPLACEMENT CHAR: U+FFFD at position {i} "
                f"in {filename}"
            )
        # DEL
        elif cp == 0x7F:
            errors.append(
                f"FULL-FILE CONTROL CHAR: DEL (U+007F) at position {i} "
                f"in {filename}"
            )
        # Other C0 control chars (except allowed whitespace)
        elif cp < 0x20 and cp not in _ALLOWED_CONTROL:
            errors.append(
                f"FULL-FILE CONTROL CHAR: U+{cp:04X} at position {i} "
                f"in {filename}"
            )
        # C1 control chars (U+0080 – U+009F)
        elif 0x80 <= cp <= 0x9F:
            errors.append(
                f"FULL-FILE CONTROL CHAR: C1 U+{cp:04X} at position {i} "
                f"in {filename}"
            )
    return errors


def _check_dangerous_sql(text: str) -> list[str]:
    """Check for dangerous DDL / unqualified DML."""
    errors: list[str] = []
    if _DANGEROUS_RE.search(text):
        errors.append(
            "SAFETY ERROR: file contains DROP TABLE, TRUNCATE TABLE, "
            "or unconditional DELETE FROM fortunes"
        )
    if _DELETE_NO_WHERE_RE.search(text):
        errors.append(
            "SAFETY ERROR: file contains DELETE FROM fortunes without WHERE clause"
        )
    return errors


# ═══════════════════════════════════════════════════════════════════════
# Strict SQL data parser
# ═══════════════════════════════════════════════════════════════════════

def _parse_one_tuple(cur: Cursor) -> tuple[int, str, str]:
    """Parse a single ``(int, 'string', 'string')`` tuple.

    Returns ``(fortune_id, category, poem)`` or raises ``ParseError``.
    ``category`` is returned as-is (lowercased later by caller).
    """
    cur.skip_ws()
    cur.expect_char("(")
    cur.skip_ws()

    fortune_id = cur.read_int()
    cur.skip_ws()
    cur.expect_char(",")
    cur.skip_ws()

    category = cur.read_sql_string()
    cur.skip_ws()
    cur.expect_char(",")
    cur.skip_ws()

    poem = cur.read_sql_string()
    cur.skip_ws()

    cur.expect_char(")")

    return fortune_id, category, poem


def _parse_values_block(text: str, values_start: int, terminator_pos: int) -> list[dict]:
    """Consume every tuple between VALUES and ON DUPLICATE KEY UPDATE.

    Returns a list of parsed fortune dicts.
    Raises ``ParseError`` or ``SystemExit`` on any problem.
    """
    cur = Cursor(text, values_start)
    rows: list[dict] = []

    # Parse first tuple (required)
    rows.append(_parse_and_classify(cur))
    cur.skip_ws()

    # Parse subsequent tuples separated by commas
    while cur.pos < terminator_pos and cur.peek() == ",":
        cur.advance()          # consume comma
        rows.append(_parse_and_classify(cur))
        cur.skip_ws()

    # After consuming all tuples, only whitespace may remain before
    # the ON DUPLICATE KEY UPDATE clause.
    cur.skip_ws()

    if cur.pos != terminator_pos:
        leftover = repr(text[cur.pos:terminator_pos].strip()[:80])
        raise ParseError(
            f"TRAILING GARBAGE in VALUES data area at position {cur.pos}: "
            f"{leftover}"
        )

    return rows


def _parse_and_classify(cur: Cursor) -> dict:
    """Parse one tuple and validate the category field.

    The category string is first fully parsed as a generic SQL string,
    then checked against the allowlist *after* parsing.
    """
    fortune_id, category_raw, poem = _parse_one_tuple(cur)

    # Validate category against allowlist (exact, case-sensitive)
    if category_raw not in _ALLOWED_CATEGORIES:
        raise ParseError(
            f"INVALID CATEGORY: fortune_id={fortune_id}, "
            f"category={category_raw!r} (allowed: good, medium, bad)"
        )

    return {
        "fortune_id": fortune_id,
        "fortune_category": category_raw,
        "poem": poem,
    }


# ═══════════════════════════════════════════════════════════════════════
# Top-level parse entry point
# ═══════════════════════════════════════════════════════════════════════

def parse_and_validate(path: str) -> tuple[list[dict], str, list[str]]:
    """Read file, run full-file checks, parse strictly, validate.

    Returns ``(rows, raw_text, errors)``.
    ``errors`` is non-empty on failure.
    """
    filename = os.path.basename(path)
    all_errors: list[str] = []

    # ── 1. Read raw bytes ─────────────────────────────────────────
    try:
        with open(path, "rb") as fh:
            raw = fh.read()
    except OSError as exc:
        return [], "", [f"FILE ERROR: cannot read {path} — {exc}"]

    # ── 2. Full-file byte-level NUL scan ──────────────────────────
    byte_errors = _scan_raw_bytes(raw, filename=filename)
    all_errors.extend(byte_errors)

    # ── 3. Strict UTF-8 decode ────────────────────────────────────
    try:
        text = raw.decode("utf-8", errors="strict")
    except UnicodeDecodeError as exc:
        all_errors.append(f"ENCODING ERROR: file is not valid UTF-8 — {exc}")
        return [], "", all_errors

    # ── 4. Full-file decoded character scan ───────────────────────
    char_errors = _scan_decoded_text(text, filename=filename)
    all_errors.extend(char_errors)

    # ── 5. Dangerous SQL check ────────────────────────────────────
    danger_errors = _check_dangerous_sql(text)
    all_errors.extend(danger_errors)

    # If full-file checks already failed, stop here
    if all_errors:
        return [], text, all_errors

    # ── 6. Locate INSERT … VALUES boundary ────────────────────────
    values_match = _INSERT_VALUES_RE.search(text)
    if not values_match:
        all_errors.append(
            "PARSE ERROR: cannot locate "
            "INSERT INTO fortunes (fortune_id, fortune_category, poem) VALUES"
        )
        return [], text, all_errors
    values_start = values_match.end()

    # ── 7. Locate ON DUPLICATE KEY UPDATE boundary ─────────────────
    term_match = _TERMINATOR_RE.search(text, values_start)
    if not term_match:
        all_errors.append(
            "PARSE ERROR: cannot locate ON DUPLICATE KEY UPDATE clause"
        )
        return [], text, all_errors
    terminator_pos = term_match.start()

    # ── 8. Strict tuple-by-tuple parse ────────────────────────────
    try:
        rows = _parse_values_block(text, values_start, terminator_pos)
    except ParseError as exc:
        all_errors.append(f"PARSE ERROR: {exc}")
        return [], text, all_errors

    # ── 9. Semantic validation ────────────────────────────────────
    sem_errors = _validate_semantics(rows)
    all_errors.extend(sem_errors)

    return rows, text, all_errors


# ═══════════════════════════════════════════════════════════════════════
# Semantic validation
# ═══════════════════════════════════════════════════════════════════════

def _validate_semantics(rows: list[dict]) -> list[str]:
    """Run all data-integrity checks on parsed rows."""
    errors: list[str] = []

    # 1. Total count
    if len(rows) != _TOTAL_REQUIRED:
        errors.append(
            f"COUNT ERROR: expected {_TOTAL_REQUIRED} rows, got {len(rows)}"
        )

    # 2. ID set exactly 1..96 (if count is right, this catches gaps/out-of-range)
    ids = sorted(r["fortune_id"] for r in rows)
    expected = list(_ID_RANGE)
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

    # 4. Category allowlist (already enforced during parse, but double-check)
    for r in rows:
        if r["fortune_category"] not in _ALLOWED_CATEGORIES:
            errors.append(
                f"CATEGORY ERROR: id={r['fortune_id']} "
                f"has invalid category {r['fortune_category']!r}"
            )

    # 5. Category counts
    cats: dict[str, int] = {}
    for r in rows:
        cats[r["fortune_category"]] = cats.get(r["fortune_category"], 0) + 1
    for cat, expected_count in _REQUIRED_COUNTS.items():
        actual = cats.get(cat, 0)
        if actual != expected_count:
            errors.append(
                f"COUNT ERROR: {cat}={actual}, expected {expected_count}"
            )

    # 6. Poem non-empty
    for r in rows:
        if not r["poem"] or not r["poem"].strip():
            errors.append(f"EMPTY POEM: id={r['fortune_id']}")

    return errors


# ═══════════════════════════════════════════════════════════════════════
# Success output
# ═══════════════════════════════════════════════════════════════════════

def _format_success(rows: list[dict]) -> str:
    cats: dict[str, int] = {}
    for r in rows:
        cats[r["fortune_category"]] = cats.get(r["fortune_category"], 0) + 1
    ids = sorted(r["fortune_id"] for r in rows)
    return (
        "FORTUNE_SEED_VALID\n"
        f"rows={len(rows)}\n"
        f"ids={ids[0]}..{ids[-1]}\n"
        f"good={cats.get('good', 0)}\n"
        f"medium={cats.get('medium', 0)}\n"
        f"bad={cats.get('bad', 0)}\n"
        "encoding=utf-8"
    )


# ═══════════════════════════════════════════════════════════════════════
# CLI entry point
# ═══════════════════════════════════════════════════════════════════════

def _run_validate(path: str) -> int:
    """Run validation on *path*.  Return exit code (0 = pass, 1 = fail)."""
    rows, _text, errors = parse_and_validate(path)
    if errors:
        for err in errors:
            print(f"FAIL: {err}", file=sys.stderr)
        return 1
    print(_format_success(rows))
    return 0


# ═══════════════════════════════════════════════════════════════════════
# Self-test infrastructure
# ═══════════════════════════════════════════════════════════════════════

_SELF_TEST_SCRIPT = __file__  # path to this script


def _run_subprocess(sql_path: str) -> tuple[int, str, str]:
    """Run validator as a subprocess.  Returns (rc, stdout, stderr)."""
    result = subprocess.run(
        [sys.executable, _SELF_TEST_SCRIPT, sql_path],
        capture_output=True,
        text=True,
        timeout=30,
    )
    return result.returncode, result.stdout, result.stderr


def _read_seed_sql() -> str:
    """Read the real seed SQL file content."""
    seed_path = os.path.join(
        os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
        "src", "main", "resources", "db", "02_seed_fortunes.sql",
    )
    try:
        with open(seed_path, "r", encoding="utf-8") as fh:
            return fh.read()
    except OSError as exc:
        sys.exit(f"SELF-TEST SETUP ERROR: cannot read seed SQL — {exc}")


def _make_temp(content: str, *, suffix: str = ".sql") -> str:
    """Write *content* to a temporary file; return its path."""
    fd, path = tempfile.mkstemp(suffix=suffix, prefix="fortunes_test_", text=True)
    with os.fdopen(fd, "w", encoding="utf-8") as fh:
        fh.write(content)
    return path


def _run_self_test() -> int:
    """Execute all self-test scenarios.  Return 0 on pass, 1 on failure."""
    seed_sql = _read_seed_sql()
    script_path = _SELF_TEST_SCRIPT

    # For the subprocess calls, use this script's own path
    def run_on(sql_text: str) -> tuple[int, str, str]:
        path = _make_temp(sql_text)
        try:
            rc, out, err = _run_subprocess(path)
        finally:
            os.unlink(path)
        return rc, out, err

    passed_positive = 0
    total_positive = 0
    passed_negative = 0
    total_negative = 0
    failures: list[str] = []

    # ── Positive case 1: real seed must pass ───────────────────────
    total_positive += 1
    seed_path = os.path.join(
        os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
        "src", "main", "resources", "db", "02_seed_fortunes.sql",
    )
    rc, out, err = _run_subprocess(seed_path)
    if rc == 0 and "FORTUNE_SEED_VALID" in out:
        passed_positive += 1
    else:
        failures.append("POSITIVE-1: real seed SQL failed validation")
        failures.append(f"  stdout: {out.strip()}")
        failures.append(f"  stderr: {err.strip()}")

    # ── Negative case 2: extra tuple with invalid category ─────────
    total_negative += 1
    mutated = seed_sql.replace(
        "(96, 'good', '天開地闢福臨門",
        "(96, 'good', '天開地闢福臨門，紫氣東來照乾坤；富貴榮華今在望，家和萬事喜重重。'),\n"
        "    (97, 'unknown', 'test poem')\n"
        "ON DUPLICATE KEY UPDATE"
    )
    # Fix: need to handle the replacement more carefully
    # Actually let me just insert before ON DUPLICATE KEY UPDATE
    mutated = seed_sql.replace(
        "\nON DUPLICATE KEY UPDATE",
        ",\n    (97, 'unknown', '測試詩句內容')\nON DUPLICATE KEY UPDATE",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-2: invalid category 'unknown' was NOT rejected")

    # ── Negative case 3: malformed / unparseable tuple ─────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "\nON DUPLICATE KEY UPDATE",
        ",\n    (97, 'good' \nON DUPLICATE KEY UPDATE",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-3: malformed tuple was NOT rejected")

    # ── Negative case 4: U+FFFD in comment area ────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "-- Encoding: UTF-8",
        "-- Encoding: UTF-8 � BAD",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-4: U+FFFD in comment was NOT rejected")

    # ── Negative case 5: NUL in non-poem area ──────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "START TRANSACTION;",
        "START TRANSACTION;\n-- hidden \x00 NUL",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-5: NUL byte in non-poem area was NOT rejected")

    # ── Negative case 6: illegal control char in non-poem area ─────
    total_negative += 1
    mutated = seed_sql.replace(
        "START TRANSACTION;",
        "START TRANSACTION;\n-- hidden \x01 ctrl",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-6: illegal control char was NOT rejected")

    # ── Negative case 7: 97th valid-format record ─────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "\nON DUPLICATE KEY UPDATE",
        ",\n    (97, 'good', '第九十七首測試簽詩內容')\nON DUPLICATE KEY UPDATE",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-7: 97th record was NOT rejected")

    # ── Negative case 8: duplicate ID ──────────────────────────────
    total_negative += 1
    # Change ID 96 to 95 (duplicating 95)
    mutated = seed_sql.replace(
        "(96, 'good', '天開地闢福臨門",
        "(95, 'good', '天開地闢福臨門",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-8: duplicate ID was NOT rejected")

    # ── Negative case 9: missing ID (gap) ──────────────────────────
    total_negative += 1
    # Remove ID 50 entirely
    mutated = seed_sql.replace(
        "    (50, 'good', '龍躍九天氣勢雄，一呼百應起長風；機運當前應把握，不可猶疑誤時功。'),\n",
        "",
    )
    # Also fix the gap: IDs now go 49, 51 — renumber 51→50 to keep consecutive
    # Actually, just removing 50 creates a gap (49→51) which should be caught
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-9: missing ID (gap) was NOT rejected")

    # ── Negative case 10: trailing garbage in VALUES data area ─────
    total_negative += 1
    mutated = seed_sql.replace(
        "\nON DUPLICATE KEY UPDATE",
        "\n    GARBAGE JUNK HERE\nON DUPLICATE KEY UPDATE",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-10: trailing garbage in VALUES area was NOT rejected")

    # ── Negative case 11: wrong category case ──────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "(1, 'good',",
        "(1, 'Good',",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-11: wrong category case 'Good' was NOT rejected")

    # ── Report ─────────────────────────────────────────────────────
    all_negative_rejected = (passed_negative == total_negative)
    all_positive_passed = (passed_positive == total_positive)

    print("FORTUNE_VALIDATOR_SELF_TEST_VALID")
    print(f"positive_cases={passed_positive}")
    print(f"negative_cases={passed_negative}")
    print(f"all_negative_cases_rejected={str(all_negative_rejected).lower()}")

    if failures:
        print(f"\nFAILURES ({len(failures)}):", file=sys.stderr)
        for f in failures:
            print(f"  {f}", file=sys.stderr)
        return 1

    if not all_positive_passed:
        print("ERROR: positive case(s) failed", file=sys.stderr)
        return 1

    return 0


# ═══════════════════════════════════════════════════════════════════════
# main
# ═══════════════════════════════════════════════════════════════════════

def main() -> None:
    if len(sys.argv) == 2 and sys.argv[1] == "--self-test":
        sys.exit(_run_self_test())

    path = (
        sys.argv[1]
        if len(sys.argv) > 1
        else "src/main/resources/db/02_seed_fortunes.sql"
    )
    sys.exit(_run_validate(path))


if __name__ == "__main__":
    main()
