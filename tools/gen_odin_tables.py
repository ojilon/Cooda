#!/usr/bin/env python3
"""Generate native/odin/tables.odin from modules/logic-core BinaryTables.java.

Single source of truth for the magic-number and extension tables is the Java
class; this script keeps the Odin mirror byte-for-byte in sync.

Usage (from the repo root):
    python3 tools/gen_odin_tables.py          # writes native/odin/tables.odin
    python3 tools/gen_odin_tables.py --check  # exits 1 when the file is stale
"""

from __future__ import annotations

import argparse
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
JAVA_TABLES = (
    ROOT
    / "modules"
    / "logic-core"
    / "src"
    / "main"
    / "java"
    / "com"
    / "github"
    / "ojilon"
    / "cooda"
    / "logic"
    / "binary"
    / "BinaryTables.java"
)
ODIN_TABLES = ROOT / "native" / "odin" / "tables.odin"


def _extract_java_array(source: str, name: str) -> list[str]:
    match = re.search(
        r"public\s+static\s+final\s+String\[\]\s+" + re.escape(name) + r"\s*=\s*\{(.*?)\};",
        source,
        re.S,
    )
    if not match:
        raise SystemExit(f"Could not find {name} in {JAVA_TABLES}")
    return re.findall(r'"([^"]*)"', match.group(1))


def _odin_slice(name: str, items: list[str], comment: str) -> str:
    lines = [f"// {comment}", f"{name} :: []string{{"]
    for i in range(0, len(items), 4):
        chunk = ", ".join(f'"{item}"' for item in items[i : i + 4])
        lines.append("\t" + chunk + ",")
    lines.append("}")
    return "\n".join(lines)


def render() -> str:
    source = JAVA_TABLES.read_text(encoding="utf-8")
    magic = _extract_java_array(source, "FILE_MAGIC_NUMBERS")
    binary = _extract_java_array(source, "BINARY_FILE_FORMATS")
    text = _extract_java_array(source, "TEXT_FILE_EXTENSIONS")
    return (
        "// =============================================================================\n"
        "// native/odin/tables.odin — generated data tables (do not edit by hand)\n"
        "//\n"
        "// Mirrors modules/logic-core/.../logic/binary/BinaryTables.java so the Java and\n"
        "// Odin classifiers agree. Regenerate with:\n"
        "//   python3 tools/gen_odin_tables.py\n"
        "// =============================================================================\n"
        "\n"
        "package cooda_core\n"
        "\n"
        f"{_odin_slice('MAGIC_HEX', magic, 'Hex magic numbers, space separated (FILE_MAGIC_NUMBERS).')}\n"
        "\n"
        f"{_odin_slice('BINARY_EXTENSIONS', binary, 'Lower-case binary extensions.')}\n"
        "\n"
        f"{_odin_slice('TEXT_EXTENSIONS', text, 'Lower-case text extensions.')}\n"
    )


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify without writing")
    args = parser.parse_args()

    expected = render()
    if args.check:
        current = ODIN_TABLES.read_text(encoding="utf-8") if ODIN_TABLES.exists() else ""
        if current != expected:
            print(f"{ODIN_TABLES} is out of date; run tools/gen_odin_tables.py", file=sys.stderr)
            return 1
        print(f"{ODIN_TABLES} is up to date")
        return 0

    ODIN_TABLES.write_text(expected, encoding="utf-8")
    print(f"wrote {ODIN_TABLES.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
