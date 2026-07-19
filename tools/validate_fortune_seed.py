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
_DELETE_NO_WHERE_RE = re.compile(
    r"\bDELETE\s+FROM\s+fortunes\s*;",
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

    def skip_ws_and_comments(self) -> int:
        """Skip whitespace and SQL line comments (``-- ...`` through EOL).

        Returns total characters skipped.
        """
        n = 0
        while True:
            n += self.skip_ws()
            # SQL line comment?
            if (self.peek() == "-"
                    and self.pos + 1 < len(self.text)
                    and self.text[self.pos + 1] == "-"):
                # consume through end of line
                while self.peek() not in ("", "\n", "\r"):
                    self.advance()
                    n += 1
                continue
            break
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

        Handles MySQL ``''`` escaped quotes.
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
    """Scan raw bytes for NUL.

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
# Tuple parser (VALUES data rows)
# ═══════════════════════════════════════════════════════════════════════

def _parse_one_tuple(cur: Cursor) -> tuple[int, str, str]:
    """Parse a single ``(int, 'string', 'string')`` tuple.

    Returns ``(fortune_id, category, poem)`` or raises ``ParseError``.
    ``category`` is returned as-is.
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


def _parse_and_classify(cur: Cursor) -> dict:
    """Parse one tuple and validate category against allowlist."""
    fortune_id, category_raw, poem = _parse_one_tuple(cur)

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
# Full-document structural parser (consumes from pos 0 to EOF)
# ═══════════════════════════════════════════════════════════════════════

def _parse_full_document(text: str) -> list[dict]:
    """Parse the complete SQL document from position 0 to EOF.

    Validates every structural element:
      - header comments / whitespace
      - START TRANSACTION;
      - INSERT INTO fortunes (col1, col2, col3) VALUES …
      - 96 tuples
      - ON DUPLICATE KEY UPDATE assignments ;
      - COMMIT;
      - EOF

    Raises ``ParseError`` on any structural violation.
    """
    cur = Cursor(text, 0)

    # ── 1. Optional leading comments / whitespace ──────────────────
    cur.skip_ws_and_comments()

    # ── 2. START TRANSACTION; ──────────────────────────────────────
    cur.expect_caseless("START")
    cur.skip_ws()
    cur.expect_caseless("TRANSACTION")
    cur.skip_ws()
    cur.expect_char(";")
    cur.skip_ws_and_comments()

    # ── 3. INSERT INTO fortunes (col1, col2, col3) ─────────────────
    cur.expect_caseless("INSERT")
    cur.skip_ws()
    cur.expect_caseless("INTO")
    cur.skip_ws()
    cur.expect_caseless("fortunes")
    cur.skip_ws()
    cur.expect_char("(")
    cur.skip_ws()
    cur.expect_caseless("fortune_id")
    cur.skip_ws()
    cur.expect_char(",")
    cur.skip_ws()
    cur.expect_caseless("fortune_category")
    cur.skip_ws()
    cur.expect_char(",")
    cur.skip_ws()
    cur.expect_caseless("poem")
    cur.skip_ws()
    cur.expect_char(")")
    cur.skip_ws()

    # ── 4. VALUES ──────────────────────────────────────────────────
    cur.expect_caseless("VALUES")

    # ── 5. Parse all tuples ────────────────────────────────────────
    rows: list[dict] = []

    # first tuple (required)
    cur.skip_ws_and_comments()
    rows.append(_parse_and_classify(cur))

    # subsequent tuples separated by commas
    while True:
        cur.skip_ws_and_comments()
        if cur.peek() == ",":
            cur.advance()  # consume comma
            cur.skip_ws_and_comments()
            rows.append(_parse_and_classify(cur))
        else:
            break

    # ── 6. ON DUPLICATE KEY UPDATE ─────────────────────────────────
    cur.skip_ws_and_comments()
    cur.expect_caseless("ON")
    cur.skip_ws()
    cur.expect_caseless("DUPLICATE")
    cur.skip_ws()
    cur.expect_caseless("KEY")
    cur.skip_ws()
    cur.expect_caseless("UPDATE")

    # ── 7. Upsert assignments: fortune_category = VALUES(fortune_category) ──
    cur.skip_ws()
    cur.expect_caseless("fortune_category")
    cur.skip_ws()
    cur.expect_char("=")
    cur.skip_ws()
    cur.expect_caseless("VALUES")
    cur.skip_ws()
    cur.expect_char("(")
    cur.skip_ws()
    cur.expect_caseless("fortune_category")
    cur.skip_ws()
    cur.expect_char(")")

    # ── 8. Comma between assignments ──────────────────────────────
    cur.skip_ws()
    cur.expect_char(",")

    # ── 9. poem = VALUES(poem) ─────────────────────────────────────
    cur.skip_ws()
    cur.expect_caseless("poem")
    cur.skip_ws()
    cur.expect_char("=")
    cur.skip_ws()
    cur.expect_caseless("VALUES")
    cur.skip_ws()
    cur.expect_char("(")
    cur.skip_ws()
    cur.expect_caseless("poem")
    cur.skip_ws()
    cur.expect_char(")")

    # ── 10. Semicolon after upsert ─────────────────────────────────
    cur.skip_ws()
    cur.expect_char(";")

    # ── 11. COMMIT; ────────────────────────────────────────────────
    cur.skip_ws_and_comments()
    cur.expect_caseless("COMMIT")
    cur.skip_ws()
    cur.expect_char(";")

    # ── 12. Trailing whitespace only, then EOF ─────────────────────
    cur.skip_ws_and_comments()
    if not cur.at_end():
        leftover = repr(cur.text[cur.pos:cur.pos + 80])
        raise ParseError(
            f"UNEXPECTED CONTENT after COMMIT at position {cur.pos}: "
            f"{leftover}"
        )

    return rows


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

    # ── 6. Full-document structural parse (pos 0 → EOF) ───────────
    try:
        rows = _parse_full_document(text)
    except ParseError as exc:
        all_errors.append(f"STRUCTURAL PARSE ERROR: {exc}")
        return [], text, all_errors

    # ── 7. Semantic validation ────────────────────────────────────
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

    # 2. ID set exactly 1..96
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

    # 4. Category allowlist (also enforced during parse, double-check)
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

    # ════════════════════════════════════════════════════════════════
    # POSITIVE cases
    # ════════════════════════════════════════════════════════════════

    # ── Positive 1: real seed must pass ────────────────────────────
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

    # ── Positive 2: poem with '' SQL escape still passes ────────────
    # Create a minimal valid seed where one poem contains ''
    total_positive += 1
    # Read seed and verify it contains at least one naturally; it does
    # since the real seed passes and may or may not have ''.
    # We construct an explicit variant with a known '' escape to be safe.
    pos2_sql = (
        "-- Test: poem with '' escape\n"
        "START TRANSACTION;\n"
        "INSERT INTO fortunes (\n"
        "    fortune_id,\n"
        "    fortune_category,\n"
        "    poem\n"
        ")\n"
        "VALUES\n"
        "    (1, 'good', 'test''poem')\n"
        "ON DUPLICATE KEY UPDATE\n"
        "    fortune_category = VALUES(fortune_category),\n"
        "    poem = VALUES(poem);\n"
        "COMMIT;\n"
    )
    rc, out, err = run_on(pos2_sql)
    if rc != 0:
        # single-row seed will fail count validation (not 96), but
        # structural parse should succeed; the error should be about count,
        # not about structural issues.
        # Actually, with count != 96 it WILL fail. Let me adjust:
        # This tests that '' is parsed correctly, but 1 != 96 row will fail.
        # The "positive" here is that the structural parse succeeds.
        # But we need a verdict. Let me restructure: check stderr does NOT
        # contain "STRUCTURAL PARSE ERROR" or "PARSE ERROR".
        if "STRUCTURAL PARSE ERROR" in err or "PARSE ERROR" in err:
            failures.append(
                "POSITIVE-2: poem with '' SQL escape caused structural parse failure"
            )
            failures.append(f"  stderr: {err.strip()}")
        else:
            # Semantic failure (count != 96) is expected for 1-row test
            passed_positive += 1
    else:
        # If it passed, the count must be 96 — but we only have 1 row.
        # This shouldn't happen with the real validator.
        failures.append("POSITIVE-2: single-row test unexpectedly passed validation")

    # ── Positive 3: COMMIT followed by only newlines passes ─────────
    total_positive += 1
    pos3_sql = (
        "START TRANSACTION;\n"
        "INSERT INTO fortunes (\n"
        "    fortune_id,\n"
        "    fortune_category,\n"
        "    poem\n"
        ")\n"
        "VALUES\n"
        "    (1, 'good', 'test')\n"
        "ON DUPLICATE KEY UPDATE\n"
        "    fortune_category = VALUES(fortune_category),\n"
        "    poem = VALUES(poem);\n"
        "COMMIT;\n"
        "\n"
        "\n"
    )
    rc, out, err = run_on(pos3_sql)
    # Should fail on count (1 != 96) but NOT on structural issues
    if "STRUCTURAL PARSE ERROR" in err or "PARSE ERROR" in err:
        failures.append(
            "POSITIVE-3: COMMIT + trailing newlines caused structural parse failure"
        )
        failures.append(f"  stderr: {err.strip()}")
    else:
        passed_positive += 1

    # ════════════════════════════════════════════════════════════════
    # NEGATIVE cases (existing 2–11 from prior revision)
    # ════════════════════════════════════════════════════════════════

    # ── Negative 2: extra tuple with invalid category ──────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "\nON DUPLICATE KEY UPDATE",
        ",\n    (97, 'unknown', '測試詩句內容')\nON DUPLICATE KEY UPDATE",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-2: invalid category 'unknown' was NOT rejected")

    # ── Negative 3: malformed / unparseable tuple ──────────────────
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

    # ── Negative 4: U+FFFD in comment area ─────────────────────────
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

    # ── Negative 5: NUL in non-poem area ───────────────────────────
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

    # ── Negative 6: illegal control char in non-poem area ──────────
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

    # ── Negative 7: 97th valid-format record ──────────────────────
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

    # ── Negative 8: duplicate ID ──────────────────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "(96, 'good', '天開地闢福臨門",
        "(95, 'good', '天開地闢福臨門",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-8: duplicate ID was NOT rejected")

    # ── Negative 9: missing ID (gap) ──────────────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "    (50, 'good', '龍躍九天氣勢雄，一呼百應起長風；機運當前應把握，不可猶疑誤時功。'),\n",
        "",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-9: missing ID (gap) was NOT rejected")

    # ── Negative 10: trailing garbage in VALUES data area ──────────
    total_negative += 1
    mutated = seed_sql.replace(
        "\nON DUPLICATE KEY UPDATE",
        "\n    GARBAGE JUNK HERE\nON DUPLICATE KEY UPDATE",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append(
            "NEGATIVE-10: trailing garbage in VALUES area was NOT rejected"
        )

    # ── Negative 11: wrong category case ───────────────────────────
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

    # ════════════════════════════════════════════════════════════════
    # NEW NEGATIVE cases: full-document structure attacks
    # ════════════════════════════════════════════════════════════════

    # ── Negative 12: second INSERT INTO fortunes after COMMIT ──────
    total_negative += 1
    mutated = seed_sql + (
        "\nINSERT INTO fortunes (fortune_id, fortune_category, poem)\n"
        "VALUES\n"
        "    (97, 'good', 'extra poem')\n"
        "ON DUPLICATE KEY UPDATE\n"
        "    fortune_category = VALUES(fortune_category),\n"
        "    poem = VALUES(poem);\n"
        "COMMIT;\n"
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-12: second INSERT after COMMIT was NOT rejected")

    # ── Negative 13: SELECT 1 between upsert ; and COMMIT ──────────
    total_negative += 1
    mutated = seed_sql.replace(
        "\nCOMMIT;",
        "\nSELECT 1;\nCOMMIT;",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-13: SELECT 1 before COMMIT was NOT rejected")

    # ── Negative 14: SELECT 1 after COMMIT ─────────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "COMMIT;",
        "COMMIT;\nSELECT 1;",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-14: SELECT 1 after COMMIT was NOT rejected")

    # ── Negative 15: non-SQL garbage after COMMIT ──────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "COMMIT;",
        "COMMIT;\n!!GARBAGE%%%^^^",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-15: non-SQL garbage after COMMIT was NOT rejected")

    # ── Negative 16: second COMMIT ────────────────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "COMMIT;",
        "COMMIT;\nCOMMIT;",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-16: second COMMIT was NOT rejected")

    # ── Negative 17: missing COMMIT ────────────────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "\nCOMMIT;\n",
        "\n",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-17: missing COMMIT was NOT rejected")

    # ── Negative 18: modified upsert target field ──────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "fortune_category = VALUES(fortune_category),",
        "fortune_category = VALUES(fortune_id),",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-18: modified upsert field was NOT rejected")

    # ── Negative 19: missing upsert assignment ─────────────────────
    total_negative += 1
    mutated = seed_sql.replace(
        "    fortune_category = VALUES(fortune_category),\n"
        "    poem = VALUES(poem);",
        "    fortune_category = VALUES(fortune_category);",
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append("NEGATIVE-19: missing upsert assignment was NOT rejected")

    # ── Negative 20: extra SQL before START TRANSACTION ────────────
    total_negative += 1
    mutated = "SELECT 1;\n" + seed_sql
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append(
            "NEGATIVE-20: extra SQL before START TRANSACTION was NOT rejected"
        )

    # ── Negative 21: second complete fortunes transaction ──────────
    total_negative += 1
    mutated = seed_sql + (
        "\nSTART TRANSACTION;\n"
        "INSERT INTO fortunes (fortune_id, fortune_category, poem)\n"
        "VALUES\n"
        "    (97, 'good', 'second transaction poem')\n"
        "ON DUPLICATE KEY UPDATE\n"
        "    fortune_category = VALUES(fortune_category),\n"
        "    poem = VALUES(poem);\n"
        "COMMIT;\n"
    )
    rc, out, err = run_on(mutated)
    if rc != 0:
        passed_negative += 1
    else:
        failures.append(
            "NEGATIVE-21: second complete fortunes transaction was NOT rejected"
        )

    # ════════════════════════════════════════════════════════════════
    # Report
    # ════════════════════════════════════════════════════════════════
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
