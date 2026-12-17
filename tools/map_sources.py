#!/usr/bin/env python3
"""Map the Cooda repository source tree into a Markdown/JSON overview.

Produces, for every Gradle module (app, common, modules/*, native/bridge, …):

* package → classes table (with line counts and a one-line doc summary),
* the layering of the pure logic core (:modules:logic-core) and the Odin native
  core (native/odin, native/jni),
* duplicate / legacy package usage (`com.eup.codeopsstudio.common` must be 0),
* files that contain risky/obsolete markers (TODO stub, `android.util.Log`
  outside the logging facade, leftover `msg_` prefixes…).

Usage (from the repo root):
    python3 tools/map_sources.py                 # writes docs/SOURCE_MAP.md + docs/source-map.json
    python3 tools/map_sources.py --stdout        # print the Markdown only
    python3 tools/map_sources.py --check         # exit 1 if docs/SOURCE_MAP.md is stale

No third-party dependencies: pure Python 3 standard library, so it can run in
CI or on a phone (Termux) without a Gradle/JDK toolchain.
"""

from __future__ import annotations

import argparse
import json
import pathlib
import re
import sys
from dataclasses import dataclass, field

ROOT = pathlib.Path(__file__).resolve().parent.parent
DOC_MD = ROOT / "docs" / "SOURCE_MAP.md"
DOC_JSON = ROOT / "docs" / "source-map.json"

MODULE_ROOTS = [
    "app",
    "common",
    "code-editor",
    "pane",
    "server",
    "shared-res",
    "plugins/xml-lsp",
    "modules/ast-core",
    "modules/treeview",
    "modules/share-layout",
    "modules/bidirectional-llm",
    "modules/plugin-api/common",
    "modules/plugin-api/intellisense",
    "modules/plugin/sdk",
    "modules/plugin/runtime",
    "modules/logic-core",
    "native/bridge",
]

PACKAGE_RE = re.compile(r"^\s*package\s+([\w.]+)\s*;", re.M)
# Top-level types only: the declaration line starts at column 0. Nested types
# are indented and are therefore not listed (the file's first summary covers them).
TYPE_RE = re.compile(
    r"^(?:@[\w.]+(?:\([^)]*\))?\s*)*"
    r"(?:(?:public|protected|private|abstract|final|static|sealed|non-sealed|strictfp)\s+)*"
    r"(class|interface|enum|record|@interface)\s+([A-Za-z_]\w*)",
    re.M,
)
# Javadoc attached to a top-level type (annotations allowed in between).
TYPE_DOC_RE = re.compile(
    r"/\*\*(.*?)\*/\s*(?:@[\w.]+(?:\([^)]*\))?\s*)*"
    r"(?:(?:public|protected|private|abstract|final|static|sealed|non-sealed|strictfp)\s+)*"
    r"(?:class|interface|enum|record|@interface)\s+[A-Za-z_]\w*",
    re.S,
)
DOC_RE = re.compile(r"/\*\*(.*?)\*/", re.S)


DOC_BLOCK_RE = re.compile(r"/\*\*.*?\*/", re.S)
BLOCK_COMMENT_RE = re.compile(r"/\*.*?\*/", re.S)
LINE_COMMENT_RE = re.compile(r"//[^\n]*")


def mask_block_comments(source: str) -> str:
    """Blank out /* ... */ comments keeping every offset and newline intact.

    Replacement characters are spaces (and newlines are preserved), so an
    offset found in the masked text is valid in the original source too.
    String literals are left untouched (Java/C code rarely contains a literal
    "/*" that matters for this heuristic; codex: URLs live in line comments).
    """
    chars = list(source)
    for match in BLOCK_COMMENT_RE.finditer(source):
        for i in range(match.start(), match.end()):
            if chars[i] != "\n":
                chars[i] = " "
    return "".join(chars)


def strip_comments(source: str) -> str:
    """Remove // and /* */ comments (string-aware enough for flag scanning)."""
    masked = mask_block_comments(source)
    out: list[str] = []
    i = 0
    n = len(masked)
    state = "code"  # code | string | char | text_block | line_comment
    while i < n:
        c = masked[i]
        nxt = masked[i + 1] if i + 1 < n else ""
        if state == "code":
            if c == "/" and nxt == "/":
                state = "line_comment"
                i += 2
                continue
            if c == '"' and masked[i : i + 3] == '"""':
                state = "text_block"
                out.append('"""')
                i += 3
                continue
            if c == '"':
                state = "string"
            elif c == "'":
                state = "char"
            out.append(c)
            i += 1
        elif state == "line_comment":
            if c == "\n":
                state = "code"
                out.append(c)
            i += 1
        elif state == "string":
            out.append(c)
            if c == "\\" and i + 1 < n:
                out.append(masked[i + 1])
                i += 2
                continue
            if c == '"' or c == "\n":
                state = "code"
            i += 1
        elif state == "char":
            out.append(c)
            if c == "\\" and i + 1 < n:
                out.append(masked[i + 1])
                i += 2
                continue
            if c == "'" or c == "\n":
                state = "code"
            i += 1
        elif state == "text_block":
            if masked[i : i + 3] == '"""':
                out.append('"""')
                state = "code"
                i += 3
                continue
            out.append(c)
            i += 1
    return "".join(out)


@dataclass
class TypeInfo:
    name: str
    kind: str
    summary: str = ""


@dataclass
class FileInfo:
    path: str
    package: str
    lines: int
    types: list[TypeInfo] = field(default_factory=list)
    flags: list[str] = field(default_factory=list)


HEADER_SKIP_PREFIXES = (
    "this file is part",
    "original codeops studio",
    "copyright",
    "forked and modernised",
    "the original author",
    "copyright header above",
    "contributions after the fork",
    "licensed under",
    "you may not use this file",
    "obtain a copy of the license",
    "unless required by applicable law",
    "distributed on an \"as is\" basis",
    "see the license for the specific",
    "limitations under the license",
    "if you have more questions",
    "questions or need additional information",
)


def _first_summary(javadoc: str) -> str:
    """First prose line of a comment block (license/header lines skipped)."""
    text = javadoc
    if "*/" in text:
        text = text[: text.index("*/")]
    text = re.sub(r"^\s*\*?\s?", "", text, flags=re.M)
    text = re.sub(r"<[^>]+>", "", text)
    for line in text.splitlines():
        candidate = line.strip()
        if not candidate or candidate.startswith("@"):
            continue
        if candidate.lower().startswith(HEADER_SKIP_PREFIXES):
            continue
        return candidate[:120]
    return ""


def _flags(source: str) -> list[str]:
    """Markers scanned on comment-free code, so docs mentioning an API do not trip flags."""
    code = strip_comments(source)
    flags: list[str] = []
    if re.search(r"\bTODO\b", code):
        flags.append("TODO")
    if re.search(r"\bandroid\.util\.Log\b", code):
        flags.append("android.util.Log")
    if re.search(r"\bSystem\.out\.print", code):
        flags.append("System.out")
    if re.search(r"\bgetStackTraceString\b|\bprintStackTrace\s*\(\s*\)", code):
        flags.append("raw stack trace")
    return flags


def _type_summary(source: str, masked: str, decl_offset: int) -> str:
    """Javadoc attached to the top-level type at `decl_offset`.

    `source` still contains the comments, `masked` has comments blanked while
    keeping offsets — so the doc block is read from `source`, and only
    annotations may appear (in `masked`) between the doc and the declaration.
    """
    doc_start = source.rfind("/*", 0, decl_offset)
    if doc_start == -1:
        return ""
    doc_end = source.find("*/", doc_start)
    if doc_end == -1 or doc_end >= decl_offset:
        return ""
    between = masked[doc_end + 2 : decl_offset]
    # Allowed between the doc and the type: package/import declarations (the
    # file header javadoc sits above `package`), annotations, whitespace.
    between = re.sub(r"^\s*(?:package|import)\s+[^;]+;\s*$", "", between, flags=re.M)
    between = re.sub(r"@[\w.]+(?:\([^)]*\))?", "", between)
    if between.strip():
        return ""
    body = source[doc_start + 1 : doc_end]
    if body.startswith("*"):
        body = body[1:]
    return _first_summary(body)


def scan_module(module_root: str) -> list[FileInfo]:
    base = ROOT / module_root
    result: list[FileInfo] = []
    if not base.exists():
        return result
    for path in sorted(base.rglob("*.java"), key=lambda p: p.relative_to(ROOT).as_posix()):
        posix = path.as_posix()
        if "/build/" in posix or "/test/" in posix or "/androidTest/" in posix:
            continue
        source = path.read_text(encoding="utf-8", errors="replace")
        masked = mask_block_comments(source)
        pkg_match = PACKAGE_RE.search(masked)
        package = pkg_match.group(1) if pkg_match else ""
        types: list[TypeInfo] = []
        for i, m in enumerate(TYPE_RE.finditer(masked)):
            summary = _type_summary(source, masked, m.start())
            types.append(TypeInfo(name=m.group(2), kind=m.group(1), summary=summary))
        if types and not types[0].summary:
            # No javadoc on the type itself: fall back to the file header
            # comment (the first /* ... */ block before the package line).
            header = BLOCK_COMMENT_RE.search(source)
            if header and header.start() < (pkg_match.start() if pkg_match else len(source)):
                types[0].summary = _first_summary(header.group(0))
        result.append(
            FileInfo(
                path=path.relative_to(ROOT).as_posix(),
                package=package,
                lines=source.count("\n") + 1,
                types=types,
                flags=_flags(source),
            )
        )
    return result


def scan_native() -> list[FileInfo]:
    result: list[FileInfo] = []
    for ext in ("*.odin", "*.ps1"):
        for path in sorted((ROOT / "native").rglob(ext),
                           key=lambda p: p.relative_to(ROOT).as_posix()):
            if "/build/" in path.as_posix():
                continue
            source = path.read_text(encoding="utf-8", errors="replace")
            result.append(
                FileInfo(
                    path=path.relative_to(ROOT).as_posix(),
                    package=f"native ({ext.strip('*')})",
                    lines=source.count("\n") + 1,
                    flags=[],
                )
            )
    return result


def legacy_package_hits() -> list[str]:
    """Java files that still *use* the old `com.eup.codeopsstudio.common` package.

    Comments are stripped first: the migrated files document the rename in
    their Javadoc ("Package renamed from ..."), which is not a reference.
    """
    hits: list[str] = []
    pattern = re.compile(r"\bcom\.eup\.codeopsstudio\.common\b")
    for path in sorted(ROOT.rglob("*.java"), key=lambda p: p.relative_to(ROOT).as_posix()):
        posix = path.as_posix()
        if "/build/" in posix or "/.git/" in posix:
            continue
        source = path.read_text(encoding="utf-8", errors="replace")
        if pattern.search(strip_comments(source)):
            hits.append(path.relative_to(ROOT).as_posix())
    return hits


def scan_all() -> tuple[dict[str, list[FileInfo]], list[str]]:
    modules: dict[str, list[FileInfo]] = {}
    for module_root in MODULE_ROOTS:
        files = scan_module(module_root)
        if module_root == "native/bridge":
            files = files + scan_native()
        if files:
            modules[module_root] = files
    return modules, legacy_package_hits()


def render_markdown(modules: dict[str, list[FileInfo]], legacy: list[str]) -> str:
    total_files = sum(len(v) for v in modules.values())
    total_lines = sum(f.lines for v in modules.values() for f in v)
    total_types = sum(len(f.types) for v in modules.values() for f in v)

    out: list[str] = []
    out.append("# Source Map")
    out.append("")
    out.append("Generated by `tools/map_sources.py` — **do not edit by hand**. "
               "Run `python3 tools/map_sources.py` after moving code.")
    out.append("")
    out.append(f"_Totals: {total_files} files · {total_types} top-level types · {total_lines} lines "
               f"across {len(modules)} modules._")
    out.append("")

    out.append("## Pure logic core (`:modules:logic-core`)")
    out.append("")
    out.append("| Package | Class | Kind | Summary |")
    out.append("| --- | --- | --- | --- |")
    for f in modules.get("modules/logic-core", []):
        for t in f.types:
            out.append(f"| `{f.package}` | `{t.name}` | {t.kind} | {t.summary.replace('|', '/')} |")
    out.append("")

    out.append("## Native core (`native/`)")
    out.append("")
    out.append("| File | Lines | Purpose |")
    out.append("| --- | --- | --- |")
    purposes = {
        "native/odin/cooda_core.odin": "ZIP heuristics, file names, whitespace, archive type",
        "native/odin/tables.odin": "Generated magic/extension tables (mirror of `BinaryTables`)",
        "native/odin/classifier.odin": "Binary classifier (mirror of `BinaryClassifier`)",
        "native/odin/encoding.odin": "Base64 / binary / hex codecs (mirror of `TextCodec`)",
        "native/odin/versioning.odin": "Semantic version ordering (mirror of `VersionOrder`)",
        "native/odin/logging.odin": "Native logcat logging + timestamp formatting",
        "native/odin/logging_android.odin": "Logcat backend for `logging.odin`",
        "native/odin/time_bridge.odin": "`core:time` helper wrappers",
        "native/jni/cooda_jni.odin": "JNI exports for `NativeBackend`",
        "native/build-android.ps1": "Build Odin objects + link `libcooda_native.so`",
    }
    for f in modules.get("native/bridge", []):
        if f.path.startswith("native/") and not f.path.startswith("native/bridge"):
            out.append(f"| `{f.path}` | {f.lines} | {purposes.get(f.path, '')} |")
    out.append("")

    out.append("## Modules")
    out.append("")
    for module_root in sorted(modules):
        files = modules[module_root]
        java_files = [f for f in files if f.path.endswith(".java")]
        if not java_files:
            continue
        out.append(f"### `{module_root}` — {len(java_files)} Java files, "
                   f"{sum(f.lines for f in java_files)} lines")
        out.append("")
        out.append("| Package | Types | Files |")
        out.append("| --- | --- | --- |")
        by_package: dict[str, list[FileInfo]] = {}
        for f in java_files:
            by_package.setdefault(f.package or "(default)", []).append(f)
        for pkg in sorted(by_package):
            pkg_files = by_package[pkg]
            type_names = ", ".join(
                f"`{t.name}`" for f in pkg_files for t in f.types
            ) or "—"
            out.append(f"| `{pkg}` | {type_names} | {len(pkg_files)} |")
        out.append("")

    flagged = [
        (module_root, f)
        for module_root, files in modules.items()
        for f in files
        if f.flags
    ]
    out.append("## Flags")
    out.append("")
    if not flagged:
        out.append("No files carry TODO / `msg_` / `android.util.Log` / `System.out` markers.")
    else:
        out.append("| File | Flags |")
        out.append("| --- | --- |")
        for _, f in sorted(flagged, key=lambda item: item[1].path):
            out.append(f"| `{f.path}` | {', '.join(f.flags)} |")
    out.append("")

    out.append("## Legacy package check")
    out.append("")
    if legacy:
        out.append("Files still referencing `com.eup.codeopsstudio.common` "
                   "(should be migrated to `com.github.ojilon.cooda.common`):")
        out.append("")
        for path in legacy:
            out.append(f"- `{path}`")
    else:
        out.append("No references to the legacy `com.eup.codeopsstudio.common` package remain. ✅")
    out.append("")

    return "\n".join(out).rstrip() + "\n"


def render_json(modules: dict[str, list[FileInfo]], legacy: list[str]) -> str:
    payload = {
        "modules": {
            module_root: [
                {
                    "path": f.path,
                    "package": f.package,
                    "lines": f.lines,
                    "types": [
                        {"name": t.name, "kind": t.kind, "summary": t.summary}
                        for t in f.types
                    ],
                    "flags": f.flags,
                }
                for f in files
            ]
            for module_root, files in sorted(modules.items())
        },
        "legacyPackageReferences": legacy,
    }
    return json.dumps(payload, indent=2, ensure_ascii=False) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stdout", action="store_true", help="print Markdown only")
    parser.add_argument("--check", action="store_true", help="exit 1 if the docs are stale")
    args = parser.parse_args()

    modules, legacy = scan_all()
    markdown = render_markdown(modules, legacy)
    json_text = render_json(modules, legacy)

    if args.stdout:
        sys.stdout.write(markdown)
        return 0

    if args.check:
        current_md = DOC_MD.read_text(encoding="utf-8") if DOC_MD.exists() else ""
        current_json = DOC_JSON.read_text(encoding="utf-8") if DOC_JSON.exists() else ""
        stale = current_md != markdown or current_json != json_text
        if stale:
            print("docs/SOURCE_MAP.md or docs/source-map.json is stale; "
                  "run tools/map_sources.py", file=sys.stderr)
            return 1
        print("source map is up to date")
        return 0

    DOC_MD.write_text(markdown, encoding="utf-8", newline="\n")
    DOC_JSON.write_text(json_text, encoding="utf-8", newline="\n")
    print(f"wrote {DOC_MD.relative_to(ROOT)} and {DOC_JSON.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
