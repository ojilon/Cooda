# Cooda icon assets

The launcher, splash, notification and documentation icons are all generated
from a single vector definition in this folder. Edit the geometry/colours in
[`gen_icon_assets.py`](gen_icon_assets.py) once, re-run the two generators, and
every density/drawable in the repo updates together.

## The mark

A rounded **C** (the Cooda initial) with a **code chevron** tucked into its
opening — the "code anywhere" cursor. It is drawn on the Material 3 seed blue
already used by the app theme:

| Token | Value | Where it comes from |
| --- | --- | --- |
| Background | `#005BE4` | `seed` in `app/src/main/res/values/colors.xml` (`ic_launcher_background` now points at the same colour) |
| "C" stroke | `#FFFFFF` | — |
| Chevron stroke | `#ADC6FF` | `ic_launcher_icon` in `app/src/main/res/values/colors.xml` |

All geometry lives in a **108 × 108** viewport. Round caps mean the inked mark
is about 59.5 × 52 units, centred on (54.75, 54). The adaptive foreground uses
a 0.78 scale so the mark stays inside the 66 dp adaptive-icon safe zone (max
radius ≈ 31.7 dp of the 33 dp circle, verified with a pixel test); legacy PNGs
use a larger 1.16 scale because they have no safe-zone crop; the notification
glyph scales the mark to 20 dp inside a 24 dp viewport.

## Files

### Masters (this folder)

| File | Purpose |
| --- | --- |
| `cooda-icon.svg` | Rounded-tile icon (1024 px), source for launcher PNGs, splash and docs icon |
| `cooda-icon-round.svg` | Circular version, source for `ic_launcher_round.png` |
| `cooda-mark.svg` | Transparent full-colour mark (108 dp), adaptive foreground master |
| `cooda-mark-mono.svg` | Single-colour mark, themed-icon master |
| `cooda-stat.svg` | White 24 dp notification glyph |

### Generated Android resources

| Resource | Made from |
| --- | --- |
| `app/src/main/res/drawable/ic_launcher_background.xml` | Solid vector filled with `@color/ic_launcher_background` |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | `cooda-mark.svg` as an Android `<vector>` (white C + `@color/ic_launcher_icon` chevron) |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml` | `cooda-mark-mono.svg` (all-black paths, tinted by the launcher for Android 13+ themed icons) |
| `app/src/main/res/mipmap-*/ic_launcher.png`, `ic_launcher_round.png` | 48 dp at mdpi→xxxhdpi (48/72/96/144/192 px) |
| `app/src/main/res/drawable/ic_splash_icon.png` | 288 px rounded tile (not referenced by XML yet; kept for the splash/preview slot) |
| `app/src/main/res/drawable/ic_codeopsstudio.xml` | 24 dp tinted brand mark shown on the Welcome tab (file name kept; artwork is the Cooda mark) |
| `shared-res/src/main/res/drawable-anydpi/ic_stat_name.xml` | 24 dp vector used by FCM / `BackgroundMessagingService` |
| `shared-res/src/main/res/drawable-{m,h,xh,xxh,xxxh}dpi/ic_stat_name.png` | 24 dp white PNG fallbacks (24/36/48/72/96 px) |
| `docs/assets/icon.png` | 1024 px README icon |
| `docs/assets/cooda_banner.png` | 1280 × 420 banner for README/release notes (optional) |
| `docs/assets/cooda-icon-preview.png` | Size ladder + mono mark contact sheet |

The adaptive-icon XMLs (`app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
and `ic_launcher_round.xml`) were **not** changed; they already point at the
three drawables above.

> The three vector XMLs that are regenerated (`ic_launcher_foreground.xml`,
> `ic_launcher_monochrome.xml`, `shared-res/.../ic_stat_name.xml`) were stored
> with CRLF endings before this change; the generator writes LF so future
> diffs stay minimal. `git diff -w` hides the line-ending change.

## Regenerating

Vector masters + Android vector drawables (no dependencies, works in CI):

```bash
python3 tools/icons/gen_icon_assets.py          # writes SVG masters + XML vectors
python3 tools/icons/gen_icon_assets.py --check  # exits 1 when any output is stale
```

Raster PNGs (needs Node 18+ and [`sharp`](https://sharp.pixelplumbing.com/)):

```bash
npm install --no-save sharp
node tools/icons/render_pngs.mjs
```

`sharp` is only required when the SVG masters or PNG sizes change; ordinary
contributors never need to run it because the PNGs are committed. Add the
`--check` line to the CI/tooling step described in
[`docs/suggestions/06-build-and-ci.md`](../../docs/suggestions/06-build-and-ci.md)
when that step is introduced.

## Swapping the palette or shape

1. Edit the `BG_COLOR`, `MARK_COLOR`, `CHEVRON_COLOR`, path or scale constants
   at the top of `gen_icon_assets.py`.
2. If the background colour changes, also update
   `app/src/main/res/values/ic_launcher_background.xml`
   (`ic_launcher_background`), which is hand-maintained XML.
3. Run both generators. The banner in `render_pngs.mjs` embeds its own gradient
   stops; adjust those if the brand palette moves.

## Design constraints to keep

- Keep the **monochrome** layer a flat silhouette (one colour, no chevron
  contrast) so launcher tinting produces a clean themed icon.
- Keep the mark inside the 66 dp safe circle of the 108 dp adaptive canvas
  (scale ≤ ~0.80 with the current geometry).
- Notification glyphs must be white on transparent — Android tints them for
  the status bar, and coloured layers turn into grey blocks.
- Legacy launcher PNGs keep a transparent background outside the rounded tile
  (and the round variant is a true circle) so third-party launchers do not show
  square corners.
