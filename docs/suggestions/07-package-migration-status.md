# 07 — Package migration status (`com.eup.*` → `com.github.ojilon.cooda.*`)

## Done on this branch

The duplicated `com.eup.codeopsstudio.common` package (30 files in the old
tree + 21 in the new tree) was collapsed into
`com.github.ojilon.cooda.common`:

- Legacy-only files moved into the new namespace and repackaged:
  `FileLogListener`, `SystemArchitecture`, `sync/{LocalSync,Sync}`,
  `util/{TextWatcherAdapter,RecyclerViewOnScrollListener,UriUtils,LanguageInfoBuilder}`,
  `archive/ZIPArchive`.
  (`sync/sharedpreferences/*` became `common.sync.*`; `archive/Archive.java`
  was an exact duplicate and was deleted.)
- All app imports repointed (`IdeApplication`, `GitUI`, `ContextualObserver`,
  `CommandPaletteDialog`, `ZIPFilePickerDialogFragment`, `IdeLogsFragment`,
  `OutPutFragment`, `SearchManager`, `PluginFragment`).
- `tools/map_sources.py` reports **zero** remaining references to
  `com.eup.codeopsstudio.common` (comment-aware scan).

New package created on this branch:

- `com.github.ojilon.cooda.logic.*` (`:modules:logic-core`), 53 Java files in
  the `com.github.ojilon.cooda` tree including tests.
- `com.github.ojilon.cooda.nativebridge` (existing), `com.github.ojilon.cooda.res`
  (`shared-res` namespace), `com.github.ojilon.cooda.common` (`:common`),
  `com.github.ojilon.cooda.ast.core` (`:modules:ast-core`).

## Remaining `com.eup.*` packages (counts from the source map)

| Package root | Files | Module | Decision |
| --- | --- | --- | --- |
| `com.eup.codeopsstudio.ui.*` | 63 | app | Rename last (biggest churn, touches layouts via view-binding generated classes + `R`) |
| `com.eup.codeopsstudio.util.*` | 16 | app | Rename after `ui`; `Wizard` etc. |
| `com.eup.codeopsstudio.palette.*` | 14 | app | Small; rename when touching palette (doc 03) |
| `com.codeops.plugin.sdk` | 13 | modules/plugin/sdk | Plugin SDK: **keep** unless a compat shim is planned — it is a published API for external plugins |
| `com.eup.codeopsstudio.git.*` | 10 | app | Rename with `ui` wave |
| `com.eup.codeopsstudio.editor.*` | 9 | app | Wraps `code-editor` module (`com.eup.codeopsstudio.editor`) |
| `com.eup.codeopsstudio.pane.*` | 8 | pane module | Rename when the pane module is revamped |
| `com.eup.codeopsstudio.domain.*` | 7 | app | Rename with app wave |
| `com.eup.codeops.plugin.*` | 7 | plugins/xml-lsp | Plugin-process module; keep or rename with plugin-api |
| `com.eup.codeopsstudio.plugin.*` | 6 | app | app plugin manager |
| `com.eup.codeopsstudio.models.*` | 5 | app | app wave |
| `com.eup.codeopsstudio.tv.*` | 5 | modules/treeview | Standalone tree view lib; optional |
| `com.eup.codeopsstudio` (root) | 4 | app | `IdeApplication`, `MainActivity`, `MainFragment`, `CodeOpsGlideModule` — rename in the same wave as `ui` |
| `com.eup.codeopsstudio.logger.*` | 4 | app | Could move to `common.logging` (see 01) |
| `com.eup.codeopsstudio.service.*` | 4 | app | app wave |
| `com.eup.codeops.intellisense.*` | 4 | modules/plugin-api/intellisense | plugin API: keep |
| `com.eup.codeops.bidirectionalllm` | 2 | modules/bidirectional-llm | optional |
| `com.eup.libraries.sharelayout` | 2 | modules/share-layout | third-party-ish library namespace: keep |
| `com.eup.codeops.ast.core` | 18 | modules/ast-core | Namespace is `com.eup.codeops.ast.core`; only consumer is `app/.../BaseFragment:40`. Rename with ast-core 0.2.0 or keep for ABI compat |

**Do not migrate** (external/API surfaces): `com.codeops.plugin.sdk`,
`com.eup.codeops.bidirectionalllm` maybe, `com.eup.libraries.sharelayout`,
and `com.github.ojilon.cooda.nativebridge` (already new).

## Recommended order

1. **App root + models + logger + domain** (small, no layout coupling):
   move `IdeApplication`, `MainActivity`, `MainFragment`, `CodeGlideModule`,
   `models/*`, `domain/*`, `logger/*` into `com.github.ojilon.cooda.app.*`
   (suggested root: `com.github.ojilon.cooda.app`). The manifest
   `android:name=".IdeApplication"` is `com.eup.codeopsstudio.IdeApplication`
   today — update `AndroidManifest.xml` in the same commit, plus
   `MainActivity`'s `android:name` if it is the launcher.
2. **`util` + `service`** — they depend on `models` and `IdeApplication`.
3. **`ui` + `editor` + `git`** — the big one. Do it with a script per package:
   ```shell
   # Example for one package (run from repo root, grep first!)
   grep -rl "com\.eup\.codeopsstudio\.ui\.explore" app/src | \
     xargs sed -i 's/com\.eup\.codeopsstudio\.ui\.explore/com.github.ojilon.cooda.app.ui.explore/g'
   ```
   plus `git mv` the directories. View-binding class names (`FragmentXBinding`)
   are derived from layout names, not package names, so they are unaffected.
   `R` imports: keep `com.eup.codeopsstudio.R` as the app's R package unless
   you also change `namespace` in `app/build.gradle` (`com.eup.codeopsstudio`)
   — **do not change `applicationId`** (that changes the installed app
   identity / Play upload key path). Changing `namespace` is optional and
   only affects generated `R`/`BuildConfig` imports.
4. **`code-editor`, `pane`, `server`, `plugins/*`** — module-by-module,
   independent of the app wave.
5. **`modules/ast-core`** — breaking change for any external consumer;
   coordinate with a version bump.

## Guardrail

After each wave run:

```shell
python3 tools/map_sources.py          # regenerate; "Legacy package check" must stay clean
python3 tools/map_sources.py --check  # CI gate
./gradlew :app:compileDebugJavaWithJavac
```

`map_sources.py`'s legacy check currently only matches
`com.eup.codeopsstudio.common`. If you want it to track the whole migration,
extend the regex in `tools/map_sources.py`:

```python
# tools/map_sources.py
LEGACY_PACKAGE_RE = re.compile(r"\bcom\.eup\.codeopsstudio\.(?!common\b)")
```

and report the per-root counts (the table above was produced by a one-off
scan). Keep the strict `common` check separate until the app wave is done.

## Note on Kotlin-free policy

All modules are Java-only (`ExampleUnitTest` even documents "Kotlin-free").
Keep new code in Java to match; the logic-core module is `java-library` with
`sourceCompatibility = JavaVersion.VERSION_21`.
