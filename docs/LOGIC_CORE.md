# Logic Core (`:modules:logic-core`)

Pure-Java logic shared by the Android app and any JVM-side tooling. **No Android
types** are allowed here: no `Context`, no `android.*`, no `androidx.*` — only
`java.*`. That is what makes it unit-testable on a desktop JVM and keeps a
one-to-one mapping with the Odin native core (`native/odin/`).

```
modules/logic-core/
├── build.gradle                    // java-library, Java 21, JUnit test dep
└── src/
    ├── main/java/com/github/ojilon/cooda/logic/
    │   ├── binary/   BinaryTables, BinaryClassifier
    │   ├── io/       FileNameOrder
    │   ├── logging/  LogEntry, LogGate, LogFormatter, LogSink, OriginAware, CoodaLog,
    │   │             StackTraces, ThrowableUtils
    │   ├── text/     TextCodec, FileNames, Slice, CommandIndex
    │   ├── time/     DateFormats
    │   └── versioning/ VersionOrder (+ ReleaseStage)
    └── test/java/com/github/ojilon/cooda/logic/   JUnit 4 tests (same packages)
```

## Modules

### `binary` — is this file binary?

* `BinaryTables` — `FILE_MAGIC_NUMBERS` (59 hex magic prefixes),
  `BINARY_FILE_FORMATS` (261 extensions), `TEXT_FILE_EXTENSIONS` (267 extensions).
  *Fix:* the old text table entries were all prefixed `msg_`, so nothing matched;
  the prefix is stripped here.
* `BinaryClassifier` — immutable value object.
  * score = magic (+6) + entropy ≥ 6.5 (+4 × min(1, len/256)) + binary
    content (+2) + binary extension (+1)
  * threshold = `max(1, round(6 × (1 − aggressiveness)))`
  * `withAggressiveness(double)` validates 0..1 (the old code checked its own
    field instead of the argument)
  * `CharsetProbe` is pluggable: default `UTF8` (validates the sample once);
    Android passes a probe backed by `EncodingDetector`
  * `containsBinaryContent` only scans the bytes actually read, not the whole
    zero-filled buffer

### `logging` — gate → origin → trace → sinks

`CoodaLog` is the only stateful class; everything else is a value/helper.

| Type | Role |
| --- | --- |
| `LogEntry` | record `(timestampMillis, Level, tag, message, origin, trace)`; `Level` labels match the app's strings (`WARN` → `"WARNING"`) |
| `LogGate` | `debug()` allows everything; `release()` allows WARN and ERROR only |
| `LogFormatter` | `formatListenerLine` = `[ts] [LEVEL/Tag] msg (at Origin)\n<trace>`; `formatCompact` = `E/Tag: msg (at Origin)` |
| `LogSink` | functional interface `write(LogEntry)`; sinks are isolated (a throwing sink never stops the others) |
| `OriginAware` | builds an entry: captures the caller outside the logging packages and formats the throwable trace |
| `StackTraces` | full cause-chain trace with common frames removed; `callerOrigin()`; `appFrames(t, n)`; `shortOrigin` |
| `ThrowableUtils` | legacy-compatible static facade over `StackTraces` (moved here from `app/.../util/ThrowableUtils.java`) |

**Redesign summary**

* WARN and ERROR always pass the gate (previously `ILog.mode(false)` — every
  release build — silenced *all* logging).
* Every entry carries its origin (`Class.method(File.java:42)`), captured from
  the stack outside `logic.logging`, `ILog`, `Logger`, `java.lang.Thread`.
  Test classes are never treated as internal, so log tests see themselves.
* Errors keep the full stack trace (cause chain, shared frames removed).
* Timestamps use `java.time` (API 26+). `DateFormats` replaced the
  `SimpleDateFormat` code: immutable and thread-safe.

### `text` — encoders and names

* `TextCodec` — Base64 (padded, tolerates whitespace/missing padding),
  binary string encode/decode, HTML encode, URL encode/decode
  (charset-aware; malformed `%` becomes `%25`).
* `FileNames` — `extensionOf`, `extensionLower`, `nameWithoutExtension`,
  `findFreeName(path, exists)` → `" (2)"`, `" (3)"`…, `blank`,
  `isValidTextFile` (fixed the `i <= len` off-by-one).
* `Slice` — clamped `between/from/beforeFirst/afterFirst/beforeLast/afterLast`,
  `collapseWhitespace`, `truncate`.
* `CommandIndex<T>` — case-insensitive prefix trie (`put/get/startsWith/contains/size`),
  used by `palette/ast/CommandTrie` (previously an empty stub).

### `versioning`

`VersionOrder.INSTANCE` is a `Comparator<String>`:
trim → lower-case → spaces to `-`; split `core-label`; numeric core compare;
labels by stage `ALPHA < BETA < RC < PR < STABLE` (prefix match, unknown → STABLE).
`ReleaseStage` is the single source for the app's `ReleaseType` enum.

### `io`

`FileNameOrder` — directory-first + case mode (`SENSITIVE/INSENSITIVE/SYSTEM`);
nulls sort first; matches the legacy `common.io.comparator` ordering.

### `time`

`DateFormats` — `java.time` formatting. A null/blank zone means the system
default (same as `SimpleDateFormat` without `setTimeZone`); unknown ids fall
back to UTC. The old `FormatDateUseCase(User)` used the date *pattern* as the
time zone — that bug is fixed in the app class.

## Relationship with the Odin core

`native/odin/` mirrors the pure parts of this module so the native path and
the JVM path give identical answers:

| Java | Odin |
| --- | --- |
| `BinaryTables` | `tables.odin` (generated by `tools/gen_odin_tables.py`) |
| `BinaryClassifier` | `classifier.odin` (`make_classifier`, `is_binary`) |
| `TextCodec` base64/binary | `encoding.odin` |
| `VersionOrder` | `versioning.odin` (`version_compare`) |
| `LogFormatter` timestamp | `logging.odin` (`format_timestamp`, `log_native`) |
| `FileNames` / `FileUtil` names | `cooda_core.odin` (existing) |

`tools/gen_odin_tables.py --check` fails when `tables.odin` drifts from the
Java tables.

## Consumers

* `:common` (`api project(":modules:logic-core")`): `ILog` is a thin facade over
  `CoodaLog`; `EncodeUtils` → `TextCodec`; `FileUtil` → `FileNames`.
* `:app`: `Logger` (UI panel) adds origin + traces; `BinaryFileChecker` →
  `BinaryClassifier`; `FormatDateUseCase` → `DateFormats`; `VersionComparator`/
  `ReleaseType` → `VersionOrder`; `CommandTrie` → `CommandIndex`;
  `FileManager.isValidTextFile` → `FileNames`.
* `:native:bridge`: `NativeBackend`/`Bridge` fall back to `BinaryClassifier`,
  `VersionOrder` and `TextCodec` when the `.so` is not loaded.

## Testing

```
./gradlew :modules:logic-core:test
```

Tests: `BinaryClassifierTest`, `TextCodecTest`, `FileNamesTest`,
`VersionOrderTest`, `LoggingCoreTest`, `FileNameOrderTest`.
