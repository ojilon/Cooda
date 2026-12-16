# Modernisation — remaining suggestions (documentation-first)

This folder holds **detailed, compile-free suggestions** for the parts of the
codebase that were *not* rewritten yet. Each document contains concrete code
snippets (Java and/or Odin) that you can paste in directly; nothing here is
claimed to have been compiled. Where a snippet replaces an existing file, the
document shows the full replacement block and the exact file path.

The work already committed on this branch is described in:

- [`docs/LOGIC_CORE.md`](../LOGIC_CORE.md) — the new `:modules:logic-core`
  pure-Java module (binary classifier, logging core, text codecs, version
  order, date formats, command index) and its Odin mirror.
- [`docs/SOURCE_MAP.md`](../SOURCE_MAP.md) — generated module/package map
  (`tools/map_sources.py`).
- [`docs/NATIVE_BRIDGE.md`](../NATIVE_BRIDGE.md) — JNI rules (being updated
  alongside these docs).

## Index of suggestions

| # | Document | Scope |
| --- | --- | --- |
| 01 | [`01-logging-redesign.md`](01-logging-redesign.md) | UI logging (`Logger`, `LogLevel`, `LogModel`, `LogAdapter`, `MainFragment`), `Files` in `plugin-api`/`xml-lsp`, crash path |
| 02 | [`02-java-bugs-and-cleanup.md`](02-java-bugs-and-cleanup.md) | Known small bugs and dead code left in untouched files (`UriUtils`, `LocalSync`, `User` locale, `CrashActivity` message, `PluginScanner` raw trace, `app/build.gradle` cmake leftovers…) |
| 03 | [`03-command-palette.md`](03-command-palette.md) | Palette providers: replace dummy seeds with real data; `CommandTrie` usage in all providers |
| 04 | [`04-testing-strategy.md`](04-testing-strategy.md) | What to test where: JVM tests for `logic-core`, Robolectric/instrumented tests for the Android facades |
| 05 | [`05-odin-native-roadmap.md`](05-odin-native-roadmap.md) | What to move into Odin next, exact JNI signatures, build script fixes |
| 06 | [`06-build-and-ci.md`](06-build-and-ci.md) | Gradle/CI: JDK 21 (done), unit test wiring, `tools/*.py --check` in CI, release checks |
| 07 | [`07-package-migration-status.md`](07-package-migration-status.md) | What is left of `com.eup.*` vs `com.github.ojilon.cooda.*` and when to migrate each module |

## Ground rules used in these notes

1. **No Android types in `:modules:logic-core`.** Anything that needs
   `Context`, `View`, `android.*` stays in `:common` / `:app` as a thin facade.
2. **Pure logic first, then the facade.** Every facade that hides a snippet
   below delegates to an existing `logic-core` class — see the API table in
   `docs/LOGIC_CORE.md`.
3. **Suggestions are snippets, not patches.** Where a document proposes a
   *new package/directory* (currently only
   `app/src/main/java/com/eup/codeopsstudio/logger/sink/`), a `README.md`
   stub has been committed there so the path exists in the tree and points
   back to the doc. Other proposed files (e.g. `native/odin/archive.odin`,
   `palette/registry/PaletteRouter.java`, `RingBufferSink.java`) live in
   existing packages and are shown only as snippets in the docs.
4. **Verification when you apply them.** `./gradlew :modules:logic-core:test`
   for the pure core, `./gradlew :app:compileDebugJavaWithJavac` for the app
   facades, `python3 tools/gen_odin_tables.py --check` and
   `python3 tools/map_sources.py --check` for the generated artifacts.
