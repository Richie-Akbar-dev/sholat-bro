#!/usr/bin/env python3
"""Fast, dependency-free integrity checks for the bundled Qur'an data."""

from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
QURAN_DIR = ROOT / "app" / "src" / "main" / "assets" / "quran"
EXPECTED_SURAHS = 114
EXPECTED_VERSES = 6236


def fail(message: str) -> None:
    print(f"Qur'an asset validation failed: {message}", file=sys.stderr)
    raise SystemExit(1)


def main() -> None:
    files = sorted(
        (path for path in QURAN_DIR.glob("*.json") if path.stem.isdigit()),
        key=lambda path: int(path.stem),
    )
    if len(files) != EXPECTED_SURAHS:
        fail(f"expected {EXPECTED_SURAHS} numbered surah files, found {len(files)}")

    expected_file_numbers = list(range(1, EXPECTED_SURAHS + 1))
    actual_file_numbers = [int(path.stem) for path in files]
    if actual_file_numbers != expected_file_numbers:
        fail("numbered surah files must be contiguous from 1 through 114")

    total_verses = 0
    for path in files:
        try:
            verses = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as error:
            fail(f"could not read {path.relative_to(ROOT)}: {error}")
        if not isinstance(verses, list) or not verses:
            fail(f"{path.relative_to(ROOT)} must contain a non-empty verse array")
        expected_numbers = list(range(1, len(verses) + 1))
        actual_numbers = [verse.get("number") if isinstance(verse, dict) else None for verse in verses]
        if actual_numbers != expected_numbers:
            fail(f"{path.relative_to(ROOT)} has missing or out-of-order verse numbers")
        total_verses += len(verses)

    if total_verses != EXPECTED_VERSES:
        fail(f"expected {EXPECTED_VERSES} verses, found {total_verses}")

    print(f"Qur'an assets valid: {len(files)} surahs, {total_verses} verses.")


if __name__ == "__main__":
    main()
