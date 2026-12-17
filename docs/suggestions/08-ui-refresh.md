# 08 — UI refresh: concept images + colocated suggestions

**Status: documentation only.** Nothing in this document changes the app. No
Java, Kotlin or resource file was modified; the snippets below and in the five
colocated notes are proposals. They have **not been compiled** (see the ground
rules in [`README.md`](README.md)).

This is the umbrella note for the UI work. Each screen also has a `README.md`
planted in the package where the new files would live, so the path exists in
the tree and the suggestion is discoverable from the code, not only from
`docs/`:

| Screen | Concept image | Colocated note (suggested files live here) |
| --- | --- | --- |
| Command palette | [`assets/ui-command-palette.png`](assets/ui-command-palette.png) | `app/src/main/java/com/eup/codeopsstudio/palette/ui/README.md` |
| Source control | [`assets/ui-source-control.png`](assets/ui-source-control.png) | `app/src/main/java/com/eup/codeopsstudio/ui/explore/vcs/README.md` |
| IDE logs panel | [`assets/ui-logs-panel.png`](assets/ui-logs-panel.png) | `app/src/main/java/com/eup/codeopsstudio/logger/ui/README.md` |
| Editor chrome | [`assets/ui-editor-chrome.png`](assets/ui-editor-chrome.png) | `app/src/main/java/com/eup/codeopsstudio/ui/editor/code/status/README.md` |
| Welcome / home | [`assets/ui-welcome-home.png`](assets/ui-welcome-home.png) | `app/src/main/java/com/eup/codeopsstudio/ui/editor/panes/welcome/README.md` |

The images are **hand-built SVG mockups** rendered with `sharp`, not
screenshots of a running build. Renderer: `tools/ui-concepts/render_concepts.mjs`
(instructions in `tools/ui-concepts/README.md`), output 868 × 1850 CSS px at
2× (`1736 × 3700` PNG, ~1.7 MB for the set). Change the mockup, re-run the
renderer, re-read the table above — the PNGs are checked in, so a stale image
is a real defect.

## What the refresh is for

The app already has the functionality the mockups show — palette scopes,
`RecentProjectsBottomSheetDialogFragment`, log lists, a `PaneWindow` with tabs
and breadcrumbs. The problems are presentation and duplication:

1. **No single visual language.** `Logger` hard-codes `int` colours
   (`0xFF0D47A1`, `0xFFFF7043`, `0xFFFF0000`), `palette_keycap.xml` hard-codes
   `#15808080`, the welcome pane stacks four full-width buttons, and the log
   row is one concatenated `String` in a 12 sp `TextView`. Light, night and
   `sw600dp` all exist as resource variants, but a hard-coded colour ignores
   them.
2. **The palette is a plain list.** Providers already return grouped items and
   keycap shortcuts (`PaletteItem.shortcut`), but the dialog has no chip row,
   no tag pills and no grouping header styling — the information is computed
   and then thrown away at render time.
3. **Two panes are placeholders.** `fragment_vsc.xml` is the string
   "Version Source Control!"; the editor has no caret/encoding line. Both are
   the cheapest visible wins.
4. **Dispatch by reflection.** Welcome actions run through
   `callFragmentMethod(MainFragment.TAG, "…FromManager")`, so renaming a method
   in `MainFragment` breaks the home screen at runtime with no compile error.

## The five concepts

### 1. Command palette — `ui-command-palette.png`

Prefix chips (`> actions`, `@ symbols`, `@syntax language`, `: line`,
`? help`), grouped results with a highlighted match, tag pill + `Ctrl+G` style
keycap on the right.

- New: `palette/ui/PalettePrefix`, `PaletteChipsBinder`, `PaletteResultStyle`,
  `view_palette_prefix_chips.xml`, `item_palette_command.xml`.
- Reuses: `PaletteRegistry` longest-prefix matching, `PaletteItem.shortcut`,
  `dialog_command_palette.xml` ids (`etSearch`, `divider`, `recyclerView`).
- **Fix in the same pass** (they are bugs, not polish, and the UI cannot hide
  them): `case KeyEvent.KEYCODE_ENTER | KeyEvent.KEYCODE_NUMPAD_ENTER:` is a
  bitwise OR that matches no key, and `performSearch` resets the selected row
  on every keystroke. Details in
  [`03-command-palette.md`](03-command-palette.md).

### 2. Source control — `ui-source-control.png`

Repo header, branch row (`⎇ main ↑2 ↓0 · 3 changes`), commit box,
`CHANGES`/`HISTORY` sections, Fetch/Pull in the overflow.

- New: `ui/explore/vcs/SourceControlFragment`, `ChangeListAdapter`,
  `model/FileChange`, `model/RepoScreenState`, plus `git/status/GitStatusReader`
  (JGit stays in `git/` — it is imported by six files there and by nothing in
  `ui/`).
- Reuses: `CloneTask`, `GitTask`, `BatchProgressMonitor`,
  `MainViewModel.setTreeViewFragmentTreeDir(File)`, `GitUI.showCloneDialog`.
- Honest scope: show Fetch/Pull/Push **disabled** until a remote task exists —
  only clone is implemented today.

### 3. IDE logs — `ui-logs-panel.png`

`All 412 · Error 3 · Warn 11 · Info 96 · Debug 302` filter chips, level pill,
timestamp + tag line, selectable multi-line message, expandable stack trace,
and a hint card instead of an empty list.

- New: `logger/ui/LogLevelFilter`, `LogFilterBar`, `LogRowBinder`,
  `view_log_filter_chips.xml`, `item_log_entry.xml`,
  `res/color/log_level_*.xml`.
- Reuses: `IdeLogsFragment` ids (`ide_log_recyclerview`,
  `clear_ide_logs_fab`, `ide_logs_view_flipper`), `LogModel`,
  `MainViewModel.getIDELogs()/getBUILDLogs()`, `LogLevel`.
- Deleted-in-spirit: the `int` colours in `Logger` and the single-`TextView`
  `list_item_log.xml` (keep the id `logMessageView` so the old adapter still
  compiles while the new one lands).

### 4. Editor chrome — `ui-editor-chrome.png`

Tab strip with modified dot, breadcrumb, and a 24 dp status line:
`Ln 4, Col 18 · Spaces: 2 · UTF-8 · LF · Java`.

- New: `ui/editor/code/status/EditorStatusBar`, `StatusSegment`,
  `view_editor_status_bar.xml`, and `Eol` (pure, suggested for `logic-core`'s
  `text` package).
- Needs two **additive** accessors on `CodeEditorPane` (`getCurrentCharset()`,
  `getFileScope()` — both fields are private today).
- Real defect this exposes: `showStatistics()` prints
  `stats.lineSeparator = System.lineSeparator()`, i.e. the device's separator,
  so a CRLF file is reported as LF.
- Tap targets reuse existing methods: `doJumpToLine()`,
  `showCharsetSelectionDialog()`, `showLanguagePicker()`.

### 5. Welcome / home — `ui-welcome-home.png` (light theme)

Brand tile using the generated Cooda mark, a palette entry field, 2 × 2 quick
actions (New file, Open file, Open folder, Clone), four recent-project cards,
and the existing "show this pane" checkbox moved to the bottom.

- New: `ui/editor/panes/welcome/WelcomeActions`, `WelcomeRecentsAdapter`,
  `view_welcome_home.xml`, `item_welcome_action.xml`, `item_welcome_recent.xml`.
- Reuses: `Recents.initialize(context).getRecentProjects()` → `Project`,
  `GitUI`, `RecentProjectsBottomSheetDialogFragment`, `ZIPFilePickerDialogFragment`.
- Keeps every existing view id (`welcome_tv`, `slogan_tv`, `new_file`,
  `open_file`, `open_folder`, `git_vcs`, `import_zip_btn`,
  `recent_project_btn`, `options_header_tv`, `welcome_checkbox`) so
  `WelcomePane` compiles across the layout swap.

## Cross-cutting rules for whoever applies this

1. **Theme attributes only.** No colour literals in Java or in `<shape>`
   drawables; use `?attr/colorSurfaceContainer{Low,High,Highest}`,
   `?attr/colorOnSurfaceVariant`, `?attr/colorPrimary`, `?attr/colorError`.
   The M3 theme in `values/themes.xml` (+ `values-night`, `values-sw600dp`)
   already defines them. `?attr/` inside a `<shape>` needs API 21+; `minSdk`
   is 26, so it is safe.
2. **Text from resources.** The mockups' labels (`All`, `Error`, `Warn`,
   `Ln 4, Col 18`) become `strings.xml` entries with `%1$d` placeholders, not
   `String.format` with English words in code — `values-sw600dp` is not the
   only thing that will need translation.
3. **48 dp touch targets, 4 dp grid.** Icon-only buttons get a
   `contentDescription`; the status-bar segments are 24 dp tall, so they need
   `android:minHeight`/`TouchDelegate` if they are made clickable (the note
   under `ui/editor/code/status/` taps into `doJumpToLine()` etc. — keep the
   whole 24 dp strip clickable per segment, not a 4 dp glyph).
4. **Monospace only where it is data.** Code, logs, keycaps and the branch row
   are monospace (`fontFamily="monospace"` maps to the platform mono, which
   the editor does not use — the editor's fonts come from
   `PreferencesUtils.getCurrentEditorFont()`); everything else uses the default
   typeface.
5. **No list animations in the palette** (`setItemAnimator(null)` is already
   done there for a reason) and no `notifyDataSetChanged()` on the log list —
   `ListAdapter`/`DiffUtil` keeps selection and scroll stable.
6. **RTL-safe margins.** Every `layout_marginLeft/Right` in the new layouts is
   `Start/End`, and the status strip's separators are part of the label so
   they mirror with the text.
7. **`sw600dp`.** The welcome pane caps content at 560 dp and the source
   control pane keeps a fixed 24 dp gutter; the palette dialog is already
   width-capped by its theme.
8. **Nothing here changes `appId`/`namespace`** (`com.eup.codeopsstudio`), and
   resource ids referenced from Java elsewhere (`etSearch`, `divider`,
   `recyclerView`, `ide_log_recyclerview`, `clear_ide_logs_fab`,
   `logMessageView`, the welcome ids above) must survive the redesign.

## Order of work (cheapest visible value first)

1. `Logger` colours → theme attributes + `res/color/log_level_*` (no layout
   change; fixes a real dark-mode bug).
2. Editor status bar (new file, two additive getters, no refactor).
3. Log filter chips + row layout (layout + adapter only).
4. Palette chips + row layout (**plus** the two keyboard bugs).
5. Welcome pane layout swap, then `MainCommand` to kill
   `callFragmentMethod`.
6. Source control pane (largest: new JGit status reader + adapter + empty
   state).

## Verification when applied

Suggestions are not compiled here, but they are designed to be verifiable:

```bash
./gradlew :app:compileDebugJavaWithJavac            # Java snippets
./gradlew :modules:logic-core:test                  # if Eol moves into logic-core
python3 tools/gen_odin_tables.py --check            # generated tables untouched
python3 tools/map_sources.py --check                # new packages must be mapped
```

`tools/map_sources.py --check` regenerates `docs/SOURCE_MAP.md`; the five new
packages appear there the moment they exist, which is also a cheap way to spot
a package that was created but never used.

## Regenerating the concept images

```bash
ln -sfn /tmp/sharpwork/node_modules node_modules   # sharp is not vendored
node tools/ui-concepts/render_concepts.mjs
rm -f node_modules                                 # never commit the symlink
```

See `tools/ui-concepts/README.md` for the token table (`DARK`/`LIGHT` M3
tokens, `CODE` darcula palette) and the helper list the mockups are built
from.
