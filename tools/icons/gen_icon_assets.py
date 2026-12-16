#!/usr/bin/env python3
"""Generate the Cooda icon vector masters and Android vector drawables.

Single source of truth for the Cooda mark geometry ("C" + code chevron).
Everything is expressed in a 108 x 108 design canvas so the adaptive icon
foreground, the monochrome layer, the legacy PNG masters and the notification
glyph all share the same coordinates.

Usage (from the repo root):
    python3 tools/icons/gen_icon_assets.py          # writes SVG + XML assets
    python3 tools/icons/gen_icon_assets.py --check  # exits 1 when stale

Raster PNGs (mipmaps, splash, notification PNGs, docs icon) are produced from
the SVG masters by tools/icons/render_pngs.mjs (requires Node + sharp).
"""

from __future__ import annotations

import argparse
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
ICON_DIR = ROOT / "tools" / "icons"

# --- Design tokens ---------------------------------------------------------

BG_COLOR = "#005BE4"          # M3 seed (values/colors.xml -> seed)
MARK_COLOR = "#FFFFFF"        # "C" stroke
CHEVRON_COLOR = "#ADC6FF"     # chevron stroke (values/colors.xml -> ic_launcher_icon)

# Mark geometry in the 108 x 108 canvas. Stroke caps are round, so the inked
# bounding box is x: 25..84.5, y: 28..80 -> centre (54.75, 54), 59.5 x 52.
MARK_C_PATH = "M63,33.5 H43 A12.5,12.5 0 0,0 30.5,46 V62 A12.5,12.5 0 0,0 43,74.5 H63"
MARK_C_WIDTH = 11
MARK_K_PATH = "M70,43 L80.5,54 L70,65"
MARK_K_WIDTH = 8

MARK_CENTER_X = 54.75
MARK_CENTER_Y = 54.0
MARK_WIDTH = 59.5

# Scale factors relative to the 108 canvas.
ADAPTIVE_MARK_SCALE = 0.78    # inside the 66dp adaptive safe zone
LEGACY_MARK_SCALE = 1.16      # legacy launcher PNG tile (mark ~64% of width)
STAT_MARK_WIDTH = 20.0        # 24dp notification glyph -> 20dp wide mark

GPL_XML_HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!--
  ~ This file is part of CodeOps Studio.
  ~ CodeOps Studio - Code anywhere anytime
  ~ https://github.com/euptron/CodeOps-Studio
  ~ Copyright (C) 2024-2026 Etido Peter
  ~
  ~ This program is free software: you can redistribute it and/or modify
  ~ it under the terms of the GNU General Public License as published by
  ~ the Free Software Foundation, either version 3 of the License, or
  ~ (at your option) any later version.
  ~
  ~ This program is distributed in the hope that it will be useful,
  ~ but WITHOUT ANY WARRANTY; without even the implied warranty of
  ~ MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
  ~ GNU General Public License for more details.
  ~
  ~ You should have received a copy of the GNU General Public License
  ~ along with this program. If not, see https://www.gnu.org/licenses/
  ~
  ~ If you have more questions, feel free to message Etido Peter if you have any
  ~ questions or need additional information. Email: etido.up@gmail.com
  -->
"""


def fmt(value: float) -> str:
    """Format a coordinate with at most 4 decimals and no trailing zeros."""
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    return "0" if text in ("-0", "") else text


def placement(scale: float, cx: float, cy: float) -> tuple[float, float]:
    """Translate that centres the mark on (cx, cy) for the given scale.

    Android vector groups map p -> translate + scale * p, so this works both
    for <group android:translateX/Y> and for the SVG transform attribute.
    """
    return cx - scale * MARK_CENTER_X, cy - scale * MARK_CENTER_Y


# --- SVG masters -----------------------------------------------------------


def mark_svg_group(scale: float, cx: float, cy: float, *,
                   c_color: str, k_color: str) -> str:
    tx, ty = placement(scale, cx, cy)
    return (
        f'  <g transform="translate({fmt(tx)} {fmt(ty)}) scale({fmt(scale)})">\n'
        f'    <path d="{MARK_C_PATH}" fill="none" stroke="{c_color}" '
        f'stroke-width="{MARK_C_WIDTH}" stroke-linecap="round" stroke-linejoin="round"/>\n'
        f'    <path d="{MARK_K_PATH}" fill="none" stroke="{k_color}" '
        f'stroke-width="{MARK_K_WIDTH}" stroke-linecap="round" stroke-linejoin="round"/>\n'
        f'  </g>\n'
    )


def svg_document(width: int, height: int, body: str) -> str:
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" '
        f'viewBox="0 0 108 108">\n{body}</svg>\n'
    )


def rounded_icon_svg(size: int) -> str:
    body = (
        f'  <rect width="108" height="108" rx="26" fill="{BG_COLOR}"/>\n'
        + mark_svg_group(LEGACY_MARK_SCALE, 54, 54,
                         c_color=MARK_COLOR, k_color=CHEVRON_COLOR)
    )
    return svg_document(size, size, body)


def round_icon_svg(size: int) -> str:
    body = (
        f'  <circle cx="54" cy="54" r="54" fill="{BG_COLOR}"/>\n'
        + mark_svg_group(LEGACY_MARK_SCALE, 54, 54,
                         c_color=MARK_COLOR, k_color=CHEVRON_COLOR)
    )
    return svg_document(size, size, body)


def mark_only_svg() -> str:
    """Transparent background, full-colour mark (adaptive foreground source)."""
    body = mark_svg_group(ADAPTIVE_MARK_SCALE, 54, 54,
                          c_color=MARK_COLOR, k_color=CHEVRON_COLOR)
    return svg_document(108, 108, body)


def mark_mono_svg() -> str:
    """Single-colour mark on transparent (themed icon / maskable source)."""
    body = mark_svg_group(ADAPTIVE_MARK_SCALE, 54, 54,
                          c_color="#000000", k_color="#000000")
    return svg_document(108, 108, body)


def stat_svg() -> str:
    """24dp notification glyph: white mark, 20dp wide, centred."""
    scale = STAT_MARK_WIDTH / MARK_WIDTH
    body = mark_svg_group(scale, 12, 12, c_color="#FFFFFF", k_color="#FFFFFF")
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" '
        f'viewBox="0 0 24 24">\n{body}</svg>\n'
    )


# --- Android vector drawables ---------------------------------------------


def stroke_path(path_data: str, width: int, color: str) -> str:
    return (
        '        <path\n'
        f'            android:strokeColor="{color}"\n'
        f'            android:strokeWidth="{width}"\n'
        '            android:strokeLineCap="round"\n'
        '            android:strokeLineJoin="round"\n'
        f'            android:pathData="{path_data}" />\n'
    )


def adaptive_foreground_xml() -> str:
    tx, ty = placement(ADAPTIVE_MARK_SCALE, 54, 54)
    return (
        GPL_XML_HEADER
        + '\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp"\n'
        '    android:height="108dp"\n'
        '    android:viewportWidth="108"\n'
        '    android:viewportHeight="108">\n'
        '    <group\n'
        f'        android:scaleX="{fmt(ADAPTIVE_MARK_SCALE)}"\n'
        f'        android:scaleY="{fmt(ADAPTIVE_MARK_SCALE)}"\n'
        f'        android:translateX="{fmt(tx)}"\n'
        f'        android:translateY="{fmt(ty)}">\n'
        + stroke_path(MARK_C_PATH, MARK_C_WIDTH, "#FFFFFFFF")
        + stroke_path(MARK_K_PATH, MARK_K_WIDTH, "@color/ic_launcher_icon")
        + '    </group>\n'
        '</vector>\n'
    )


def adaptive_monochrome_xml() -> str:
    tx, ty = placement(ADAPTIVE_MARK_SCALE, 54, 54)
    return (
        GPL_XML_HEADER
        + '\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp"\n'
        '    android:height="108dp"\n'
        '    android:viewportWidth="108"\n'
        '    android:viewportHeight="108">\n'
        '    <group\n'
        f'        android:scaleX="{fmt(ADAPTIVE_MARK_SCALE)}"\n'
        f'        android:scaleY="{fmt(ADAPTIVE_MARK_SCALE)}"\n'
        f'        android:translateX="{fmt(tx)}"\n'
        f'        android:translateY="{fmt(ty)}">\n'
        + stroke_path(MARK_C_PATH, MARK_C_WIDTH, "#FF000000")
        + stroke_path(MARK_K_PATH, MARK_K_WIDTH, "#FF000000")
        + '    </group>\n'
        '</vector>\n'
    )


def adaptive_background_xml() -> str:
    return (
        GPL_XML_HEADER
        + '\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp"\n'
        '    android:height="108dp"\n'
        '    android:viewportWidth="108"\n'
        '    android:viewportHeight="108">\n'
        '    <path\n'
        '        android:fillColor="@color/ic_launcher_background"\n'
        '        android:pathData="M0,0h108v108h-108z" />\n'
        '</vector>\n'
    )


def stat_vector_xml() -> str:
    scale = STAT_MARK_WIDTH / MARK_WIDTH
    tx, ty = placement(scale, 12, 12)
    return (
        GPL_XML_HEADER
        + '\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp"\n'
        '    android:height="24dp"\n'
        '    android:viewportWidth="24"\n'
        '    android:viewportHeight="24">\n'
        '    <group\n'
        f'        android:scaleX="{fmt(scale)}"\n'
        f'        android:scaleY="{fmt(scale)}"\n'
        f'        android:translateX="{fmt(tx)}"\n'
        f'        android:translateY="{fmt(ty)}">\n'
        + stroke_path(MARK_C_PATH, MARK_C_WIDTH, "#FFFFFFFF")
        + stroke_path(MARK_K_PATH, MARK_K_WIDTH, "#FFFFFFFF")
        + '    </group>\n'
        '</vector>\n'
    )


def brand_tab_vector_xml() -> str:
    """24dp in-app brand mark for the Welcome tab icon (tinted by the theme)."""
    scale = 20.0 / MARK_WIDTH
    tx, ty = placement(scale, 12, 12)
    return (
        GPL_XML_HEADER
        + '\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp"\n'
        '    android:height="24dp"\n'
        '    android:tint="?android:colorControlNormal"\n'
        '    android:viewportWidth="24"\n'
        '    android:viewportHeight="24">\n'
        '    <group\n'
        f'        android:scaleX="{fmt(scale)}"\n'
        f'        android:scaleY="{fmt(scale)}"\n'
        f'        android:translateX="{fmt(tx)}"\n'
        f'        android:translateY="{fmt(ty)}">\n'
        + stroke_path(MARK_C_PATH, MARK_C_WIDTH, "#FF000000")
        + stroke_path(MARK_K_PATH, MARK_K_WIDTH, "#FF000000")
        + '    </group>\n'
        '</vector>\n'
    )


TARGETS = {
    ICON_DIR / "cooda-icon.svg": lambda: rounded_icon_svg(1024),
    ICON_DIR / "cooda-icon-round.svg": lambda: round_icon_svg(1024),
    ICON_DIR / "cooda-mark.svg": mark_only_svg,
    ICON_DIR / "cooda-mark-mono.svg": mark_mono_svg,
    ICON_DIR / "cooda-stat.svg": stat_svg,
    ROOT / "app/src/main/res/drawable/ic_launcher_background.xml": adaptive_background_xml,
    ROOT / "app/src/main/res/drawable/ic_launcher_foreground.xml": adaptive_foreground_xml,
    ROOT / "app/src/main/res/drawable/ic_launcher_monochrome.xml": adaptive_monochrome_xml,
    ROOT / "shared-res/src/main/res/drawable-anydpi/ic_stat_name.xml": stat_vector_xml,
    ROOT / "app/src/main/res/drawable/ic_codeopsstudio.xml": brand_tab_vector_xml,
}


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true",
                        help="exit 1 when a generated file is out of date")
    args = parser.parse_args(argv)

    stale: list[str] = []
    for path, build in TARGETS.items():
        expected = build()
        current = path.read_text(encoding="utf-8") if path.exists() else None
        if current == expected:
            continue
        stale.append(str(path.relative_to(ROOT)))
        if not args.check:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(expected, encoding="utf-8", newline="\n")

    if args.check:
        if stale:
            print("Icon assets are stale; re-run tools/icons/gen_icon_assets.py:")
            for entry in stale:
                print("  " + entry)
            return 1
        print("Icon assets are up to date.")
        return 0

    if stale:
        print("Wrote:")
        for entry in stale:
            print("  " + entry)
    else:
        print("Nothing to write; icon assets already up to date.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
