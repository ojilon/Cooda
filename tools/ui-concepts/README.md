# UI concept mockups

This folder renders the design concepts used by the UI suggestion docs
(`docs/suggestions/08-ui-refresh.md` and the colocated `README.md` files under
`app/src/main/java/...`). They are **hand-built SVG mockups**, not screenshots
of a running build, and they intentionally describe proposed UI, not current
behaviour.

## Outputs

All images are written to `docs/suggestions/assets/`:

| Image | Concept | Related code area |
| --- | --- | --- |
| `ui-command-palette.png` | Command palette with prefix chips, grouped matches, highlighted query and keycap footer | `palette/` |
| `ui-source-control.png` | Source control rail panel (repo header, branch row, commit box, changes, history) | `ui/explore/vcs/` |
| `ui-logs-panel.png` | IDE log panel with level filter chips and structured rows | `logger/ui/` |
| `ui-editor-chrome.png` | Editor tab strip, breadcrumb and proposed Ln/Col · encoding status bar | `ui/editor/code/status/` |
| `ui-welcome-home.png` | Welcome / home screen (light theme) with brand mark, palette entry, quick actions, recents | `ui/editor/panes/welcome/` |

## Render

```bash
npm install --no-save sharp
node tools/ui-concepts/render_concepts.mjs
```

Requires Node 18+ and [`sharp`](https://sharp.pixelplumbing.com/). The palette
colours in the script mirror the Material 3 tokens in
`app/src/main/res/values/colors.xml` (dark + light) and the Darcula editor
scheme in `code-editor/src/main/assets/editor/scheme/darcula.json`; update both
together if the theme changes.

## Editing the concepts

- Screen geometry is `390 × 844` (a typical modern phone) rendered at `2×`,
  framed inside a dark canvas with a caption above the phone.
- Helpers at the top of `render_concepts.mjs` (`text`, `icon`, `keycap`, `pill`,
  `rect`, `line`) keep the mockups consistent; icons are 24×24 grid paths.
- Each concept is one function (`commandPalette`, `sourceControl`, `logs`,
  `editorChrome`, `welcome`) and one entry in `CONCEPTS` at the bottom.

The Cooda mark drawn inside the mockups matches `tools/icons/` (the "C" plus
chevron geometry); if the icon changes, mirror the path values in
`welcome()` in `render_concepts.mjs`.
