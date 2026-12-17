#!/usr/bin/env node
/**
 * Render the UI concept mockups for docs/suggestions/assets/.
 *
 * These are *design concepts* (hand-built SVG mockups, not screenshots of
 * running code). They illustrate the UI suggestions documented next to the
 * packages they would introduce; see docs/suggestions/08-ui-refresh.md.
 *
 * Requirements: Node 18+ and sharp.
 *
 *     npm install --no-save sharp
 *     node tools/ui-concepts/render_concepts.mjs
 *
 * Outputs (docs/suggestions/assets/):
 *   ui-command-palette.png
 *   ui-source-control.png
 *   ui-logs-panel.png
 *   ui-editor-chrome.png
 *   ui-welcome-home.png
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import sharp from 'sharp';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(HERE, '..', '..');
const OUT_DIR = path.join(ROOT, 'docs', 'suggestions', 'assets');

// ---------------------------------------------------------------------------
// Tokens: Material 3 palettes mirrored from app/src/main/res/values/colors.xml
// ---------------------------------------------------------------------------

const DARK = {
  bg: '#131313',
  surface: '#131313',
  scLowest: '#0E0E0E',
  scLow: '#1B1B1B',
  sc: '#1F1F1F',
  scHigh: '#2A2A2A',
  scHighest: '#353535',
  onSurface: '#E2E2E2',
  onSurfaceVar: '#C6C6C6',
  outline: '#919191',
  outlineVar: '#474747',
  primary: '#ADC6FF',
  onPrimary: '#002B74',
  pContainer: '#3B5BA9',
  onPContainer: '#DAE2FF',
  sec: '#C0C6DD',
  secContainer: '#404659',
  onSecContainer: '#DCE2F9',
  tertiary: '#E1BBDC',
  error: '#FFB4AB',
  errorContainer: '#93000A',
  onErrorContainer: '#FFDAD6',
  warn: '#FFD48A',
};

const LIGHT = {
  bg: '#F9F9F9',
  surface: '#F9F9F9',
  scLowest: '#FFFFFF',
  scLow: '#F3F3F3',
  sc: '#EEEEEE',
  scHigh: '#E8E8E8',
  scHighest: '#E2E2E2',
  onSurface: '#1B1B1B',
  onSurfaceVar: '#474747',
  outline: '#777777',
  outlineVar: '#C4C6D0',
  primary: '#005AC1',
  onPrimary: '#FFFFFF',
  pContainer: '#DAE2FF',
  onPContainer: '#001848',
  sec: '#575E71',
  secContainer: '#DCE2F9',
  onSecContainer: '#151B2C',
  tertiary: '#735471',
  error: '#BA1A1A',
  errorContainer: '#FFDAD6',
  onErrorContainer: '#410002',
  warn: '#8A5A00',
};

const SANS = 'DejaVu Sans';
const MONO = 'DejaVu Sans Mono';

// Darcula editor colors (code-editor/src/main/assets/editor/scheme/darcula.json)
const CODE = {
  bg: '#131313',
  fg: '#d4d9d6',
  lineHighlight: '#191919',
  lineNumber: '#b3b4b5',
  lineNumberCurrent: '#ffffff',
  keyword: '#CC8242',
  string: '#6A8759',
  number: '#7A9EC2',
  annotation: '#BBB529',
  comment: '#707070',
  type: '#7A9EC2',
  method: '#FFC66D',
  member: '#9E7BB0',
  constant: '#9876AA',
  punct: '#CCCCCC',
};

// ---------------------------------------------------------------------------
// Small SVG helpers
// ---------------------------------------------------------------------------

const esc = (s) =>
  String(s)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');

function text(x, y, str, opts = {}) {
  const {
    size = 13,
    fill = '#fff',
    weight = 'normal',
    family = SANS,
    anchor = 'start',
    opacity = 1,
    letter = 0,
    style = '',
  } = opts;
  const extra = [
    letter ? `letter-spacing="${letter}"` : '',
    opacity !== 1 ? `opacity="${opacity}"` : '',
    style ? `font-style="${style}"` : '',
  ]
    .filter(Boolean)
    .join(' ');
  return `<text x="${x}" y="${y}" font-family="${family}" font-size="${size}" font-weight="${weight}" fill="${fill}" text-anchor="${anchor}" ${extra}>${esc(str)}</text>`;
}

/** Replace with rounded custom font filename resolution if needed. */
function spans(x, y, parts, opts = {}) {
  const { size = 11, family = MONO, weight = 'normal' } = opts;
  const body = parts
    .map((p) => `<tspan fill="${p.c}"${p.i ? ' font-style="italic"' : ''}>${esc(p.t)}</tspan>`)
    .join('');
  return `<text x="${x}" y="${y}" font-family="${family}" font-size="${size}" font-weight="${weight}" xml:space="preserve">${body}</text>`;
}

function line(x1, y1, x2, y2, stroke, w = 1.5, extra = '') {
  return `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${stroke}" stroke-width="${w}" stroke-linecap="round" ${extra}/>`;
}

function rect(x, y, w, h, fill, rx = 0, extra = '') {
  return `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${rx}" fill="${fill}" ${extra}/>`;
}

function circle(cx, cy, r, fill, extra = '') {
  return `<circle cx="${cx}" cy="${cy}" r="${r}" fill="${fill}" ${extra}/>`;
}

function icon(name, x, y, size, color, sw = 1.6) {
  // All icons are drawn on a 24x24 grid scaled into `size`.
  const s = size / 24;
  const g = (inner) =>
    `<g transform="translate(${x} ${y}) scale(${s})" fill="none" stroke="${color}" stroke-width="${sw / s}" stroke-linecap="round" stroke-linejoin="round">${inner}</g>`;
  switch (name) {
    case 'menu':
      return g('<path d="M4 7h16M4 12h16M4 17h16"/>');
    case 'more':
      return `<g transform="translate(${x} ${y}) scale(${s})" fill="${color}"><circle cx="12" cy="5.5" r="1.6"/><circle cx="12" cy="12" r="1.6"/><circle cx="12" cy="18.5" r="1.6"/></g>`;
    case 'search':
      return g('<circle cx="11" cy="11" r="6"/><path d="M15.5 15.5L20 20"/>');
    case 'undo':
      return g('<path d="M8 7L4 11l4 4"/><path d="M4 11h9a5.5 5.5 0 0 1 0 11h-2"/>');
    case 'redo':
      return g('<path d="M16 7l4 4-4 4"/><path d="M20 11h-9a5.5 5.5 0 0 0 0 11h2"/>');
    case 'chevron-right':
      return g('<path d="M9 5l7 7-7 7"/>');
    case 'chevron-down':
      return g('<path d="M5 9l7 7 7-7"/>');
    case 'arrow-left':
      return g('<path d="M19 12H5"/><path d="M11 6l-6 6 6 6"/>');
    case 'branch':
      return g('<circle cx="6.5" cy="6" r="2.2"/><circle cx="6.5" cy="18" r="2.2"/><circle cx="17.5" cy="8" r="2.2"/><path d="M6.5 8.2v7.6"/><path d="M17.5 10.2c0 3.8-4 4.3-7 4.6"/>');
    case 'commit':
      return g('<circle cx="12" cy="12" r="3.4"/><path d="M2.5 12h6.1M15.4 12h6.1"/>');
    case 'plus':
      return g('<path d="M12 5v14M5 12h14"/>');
    case 'close':
      return g('<path d="M6 6l12 12M18 6L6 18"/>');
    case 'check':
      return g('<path d="M5 12.5l4.5 4.5L19 7"/>');
    case 'file':
      return g('<path d="M7 3.5h7l4 4V20a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4.5a1 1 0 0 1 1-1z"/><path d="M14 3.5v4h4"/>');
    case 'folder':
      return g('<path d="M3.5 7a1.5 1.5 0 0 1 1.5-1.5h4l2 2.5h8a1.5 1.5 0 0 1 1.5 1.5v9a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 18.5z"/>');
    case 'play':
      return g('<path d="M7 5l12 7-12 7z"/>');
    case 'copy':
      return g('<rect x="8" y="8" width="11" height="12" rx="1.6"/><path d="M16 8V5.6A1.6 1.6 0 0 0 14.4 4H5.6A1.6 1.6 0 0 0 4 5.6v9.8A1.6 1.6 0 0 0 5.6 17H8"/>');
    case 'trash':
      return g('<path d="M4.5 7h15M9 7V4.8h6V7M6.5 7l1 12.2h9L17.5 7"/><path d="M10 11v5M14 11v5"/>');
    case 'download':
      return g('<path d="M12 3.5v11"/><path d="M7.5 10.5L12 15l4.5-4.5"/><path d="M4.5 19.5h15"/>');
    case 'terminal':
      return g('<rect x="3.5" y="4.5" width="17" height="15" rx="2"/><path d="M7 9.5l3 2.5-3 2.5M12.5 15H17"/>');
    case 'tune':
      return g('<path d="M4 7h9M17 7h3M4 17h3M11 17h9"/><circle cx="15" cy="7" r="2"/><circle cx="9" cy="17" r="2"/>');
    case 'gear':
      return g('<circle cx="12" cy="12" r="3.2"/><path d="M12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M18.5 5.5l-1.7 1.7M7.2 16.8l-1.7 1.7"/>');
    case 'plugin':
      return g('<rect x="4.5" y="4.5" width="6.5" height="6.5" rx="1.4"/><rect x="13" y="4.5" width="6.5" height="6.5" rx="1.4"/><rect x="4.5" y="13" width="6.5" height="6.5" rx="1.4"/><path d="M16.2 13v6.5M13 16.2h6.5"/>');
    case 'filter':
      return g('<path d="M4 5.5h16l-6 7.2V19l-4 1.5v-7.8z"/>');
    case 'eye':
      return g('<path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"/><circle cx="12" cy="12" r="2.8"/>');
    default:
      return '';
  }
}

function keycap(x, y, label, t, opts = {}) {
  const { size = 10 } = opts;
  const padX = 5;
  let units = 0;
  for (const ch of label) units += ch.codePointAt(0) > 0x2000 ? 1.35 : 0.78;
  const w = Math.max(20, units * size + padX * 2);
  return (
    `<g><rect x="${x}" y="${y}" width="${w}" height="18" rx="4" fill="${t.scHighest}" stroke="${t.outlineVar}" stroke-width="1"/>` +
    text(x + w / 2, y + 12.5, label, { size, fill: t.onSurfaceVar, family: MONO, anchor: 'middle' }) +
    '</g>'
  );
}

/** A small rounded "level pill" like ERROR / WARN. */
function pill(x, y, label, fg, bg, opts = {}) {
  const { size = 9.5, mono = true } = opts;
  const padX = 6;
  const w = label.length * size * (mono ? 0.64 : 0.62) + padX * 2;
  return (
    `<g>${rect(x, y, w, 17, bg, 4)}` +
    text(x + w / 2, y + 12, label, {
      size,
      fill: fg,
      family: mono ? MONO : SANS,
      anchor: 'middle',
      weight: 'bold',
      letter: 0.4,
    }) +
    '</g>'
  );
}

// ---------------------------------------------------------------------------
// Phone frame + chrome
// ---------------------------------------------------------------------------

const SCREEN_W = 390;
const SCREEN_H = 844;
const SCALE = 2;
const PAD = 44;
const HEADER_H = 118;

function phoneFrame(inner, { title, subtitle, light = false, bg = '#0F1115' }) {
  const canvasW = SCREEN_W * SCALE + PAD * 2;
  const screenH = SCREEN_H * SCALE;
  const canvasH = HEADER_H + screenH + PAD;
  const t = light ? LIGHT : DARK;

  const phoneX = PAD;
  const phoneY = HEADER_H;
  const body = `
  <svg xmlns="http://www.w3.org/2000/svg" width="${canvasW}" height="${canvasH}" viewBox="0 0 ${canvasW} ${canvasH}">
    <defs>
      <clipPath id="screenClip">
        <rect x="0" y="0" width="${SCREEN_W}" height="${SCREEN_H}" rx="42"/>
      </clipPath>
    </defs>
    <rect width="${canvasW}" height="${canvasH}" fill="${bg}"/>
    ${text(PAD + 4, 50, title, { size: 30, weight: 'bold', fill: light ? '#14213A' : '#F2F5FA' })}
    ${text(PAD + 4, 84, subtitle, { size: 15, fill: light ? '#55657F' : '#8F9BB0' })}
    <g transform="translate(${phoneX} ${phoneY})">
      <rect x="-8" y="-8" width="${SCREEN_W * SCALE + 16}" height="${screenH + 16}" rx="${42 * SCALE + 8}" fill="#05070A" stroke="#2B3140" stroke-width="2"/>
      <g transform="scale(${SCALE})" clip-path="url(#screenClip)">
        <rect width="${SCREEN_W}" height="${SCREEN_H}" fill="${t.bg}"/>
        ${inner}
      </g>
    </g>
  </svg>`;
  return Buffer.from(body);
}

function statusBar(t, { darkText = false } = {}) {
  const fg = darkText ? t.onSurface : '#F2F5FA';
  return `
    ${text(20, 19, '9:44', { size: 12, weight: 'bold', fill: fg })}
    <g transform="translate(${SCREEN_W - 82} 9)" fill="${fg}">
      <rect x="0" y="6" width="3" height="6" rx="1"/>
      <rect x="5" y="4" width="3" height="8" rx="1"/>
      <rect x="10" y="2" width="3" height="10" rx="1"/>
      <rect x="15" y="0" width="3" height="12" rx="1" opacity="0.35"/>
      <rect x="26" y="2.5" width="20" height="9" rx="2.4" fill="none" stroke="${fg}" stroke-width="1.3"/>
      <rect x="28" y="4.5" width="13" height="5" rx="1.2"/>
      <rect x="47.5" y="5" width="2" height="4" rx="1"/>
    </g>`;
}

function toolbar(t, { title, subtitle, menu = true, actions = ['undo', 'redo', 'more'] }) {
  const y = 28;
  const h = subtitle ? 58 : 52;
  let out = rect(0, y, SCREEN_W, h, t.surface);
  if (menu) out += icon('menu', 14, y + (h - 22) / 2, 22, t.onSurface);
  const tx = menu ? 50 : 16;
  if (subtitle) {
    out += text(tx, y + 25, title, { size: 15.5, weight: 'bold', fill: t.onSurface });
    out += text(tx, y + 43, subtitle, { size: 11, fill: t.onSurfaceVar });
  } else {
    out += text(tx, y + 32, title, { size: 30, fill: t.onSurface });
  }
  let ax = SCREEN_W - 16;
  for (const a of [...actions].reverse()) {
    ax -= 26;
    out += icon(a, ax, y + (h - 22) / 2, 21, t.onSurfaceVar);
  }
  return out;
}

// ---------------------------------------------------------------------------
// Concept 1: Command palette
// ---------------------------------------------------------------------------

function codeLine(x, y, parts) {
  return spans(x, y, parts, { size: 11.5 });
}

function commandPalette(t) {
  // Editor background (dimmed)
  let bg = rect(0, 0, SCREEN_W, SCREEN_H, '#131313');
  bg += statusBar(t);
  bg += toolbar(t, {
    title: 'MainActivity.java',
    subtitle: 'Cooda / app/src/main/java',
    actions: ['undo', 'redo', 'more'],
  });
  // fake tabs
  let tx = 12;
  for (const [label, active] of [['Welcome', false], ['MainActivity.java', true], ['strings.xml', false]]) {
    const w = label.length * 6.4 + 30;
    bg += rect(tx, 92, w, 30, active ? t.scHigh : t.sc, 8);
    bg += text(tx + 14, 112, label, { size: 11, fill: active ? t.onSurface : t.onSurfaceVar, family: MONO });
    tx += w + 6;
  }
  // dim scrim
  bg += rect(0, 0, SCREEN_W, SCREEN_H, '#000000', 0, 'opacity="0.58"');

  // Palette card
  const cx = 16;
  const cy = 96;
  const cw = SCREEN_W - 32;
  const card = [];
  // search field
  card.push(rect(cx, cy, cw, 56, t.scHigh, 16));
  card.push(`<path d="M${cx + 18} ${cy + 31} l6 -6 l6 6" stroke="${t.primary}" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>`);
  // Prefix badge
  card.push(rect(cx + 36, cy + 14, 26, 28, t.secContainer, 8));
  card.push(text(cx + 49, cy + 33, 'git', { size: 10.5, fill: t.onSecContainer, family: MONO, anchor: 'middle', weight: 'bold' }));
  // query
  card.push(text(cx + 72, cy + 34, 'git clone', { size: 17, fill: t.onSurface }));
  card.push(rect(cx + 148, cy + 18, 2, 22, t.primary));
  card.push(keycap(cx + cw - 54, cy + 19, 'Esc', t));

  // prefix hint chips
  const chips = [
    ['>', 'actions'],
    ['@', 'symbols'],
    ['@syntax', 'language'],
    [':', 'line'],
    ['?', 'help'],
  ];
  let chipX = cx + 8;
  const chipY = cy + 66;
  for (const [trigger, label] of chips) {
    const w = trigger.length * 6.2 + label.length * 5.3 + 20;
    card.push(rect(chipX, chipY, w, 26, t.sc, 13, `stroke="${t.outlineVar}" stroke-width="1"`));
    card.push(text(chipX + 8, chipY + 17, trigger, { size: 10.5, fill: t.primary, family: MONO, weight: 'bold' }));
    card.push(text(chipX + 10 + trigger.length * 6.2 + 2, chipY + 17, label, { size: 10, fill: t.onSurfaceVar }));
    chipX += w + 5;
  }

  // Results body card
  const bodyY = cy + 104;
  const bodyH = 424;
  card.push(rect(cx, bodyY, cw, bodyH, t.sc, 20));

  let y = bodyY + 26;
  const section = (label, count) => {
    card.push(text(cx + 18, y, label, { size: 10.5, fill: t.onSurfaceVar, weight: 'bold', letter: 1.1 }));
    const badge = String(count);
    card.push(rect(cx + cw - 42, y - 13, 24, 18, t.scHighest, 9));
    card.push(text(cx + cw - 30, y, badge, { size: 10.5, fill: t.onSurfaceVar, anchor: 'middle', family: MONO }));
    y += 14;
  };

  const row = ({ iconName, title: rowTitle, subtitle, tag, shortcut, selected = false, match = [] }) => {
    const rh = 52;
    if (selected) {
      card.push(rect(cx + 8, y, cw - 16, rh - 4, t.pContainer, 12));
    }
    card.push(icon(iconName, cx + 20, y + 12, 20, selected ? t.onPContainer : t.onSurfaceVar));
    // title with match highlight
    let titleParts = [{ t: rowTitle, c: selected ? t.onPContainer : t.onSurface }];
    if (match.length === 3) {
      titleParts = [
        { t: match[0], c: selected ? t.onPContainer : t.onSurface },
        { t: match[1], c: selected ? '#FFFFFF' : t.primary },
        { t: match[2], c: selected ? t.onPContainer : t.onSurface },
      ];
    }
    card.push(`<text x="${cx + 50}" y="${y + 21}" font-family="${SANS}" font-size="13.5" font-weight="bold" xml:space="preserve">${titleParts
      .map((p) => `<tspan fill="${p.c}">${esc(p.t)}</tspan>`)
      .join('')}</text>`);
    card.push(text(cx + 50, y + 38, subtitle, { size: 10.5, fill: selected ? '#D6E0FF' : t.onSurfaceVar, family: MONO }));
    let rightEdge = cx + cw - 16;
    if (shortcut) {
      let units = 0;
      for (const ch of shortcut) units += ch.codePointAt(0) > 0x2000 ? 1.35 : 0.78;
      const kw = Math.max(20, units * 10 + 10);
      card.push(keycap(rightEdge - kw, y + 12, shortcut, t));
      rightEdge -= kw + 8;
    }
    if (tag) {
      const tw = tag.length * 6.1 + 12;
      card.push(rect(rightEdge - tw, y + 12, tw, 18, selected ? '#2B4583' : t.scHighest, 5));
      card.push(text(rightEdge - tw / 2, y + 24.5, tag, { size: 9.5, fill: selected ? t.onPContainer : t.primary, anchor: 'middle', family: MONO, weight: 'bold', letter: 0.5 }));
    }
    y += rh;
  };

  section('COMMANDS', 3);
  row({
    iconName: 'terminal',
    title: 'Git: Clone repository',
    subtitle: 'Version control · clone into workspace',
    tag: 'GIT',
    shortcut: 'Ctrl+G',
    selected: true,
    match: ['Git: ', 'Cl', 'one repository'],
  });
  row({
    iconName: 'commit',
    title: 'Git: Commit all changes',
    subtitle: 'Version control · staged + unstaged files',
    tag: 'GIT',
  });
  row({
    iconName: 'download',
    title: 'Git: Pull from origin',
    subtitle: 'Version control · fast-forward current branch',
    tag: 'GIT',
  });

  y += 6;
  section('FILES', 2);
  row({
    iconName: 'file',
    title: 'GitUI.java',
    subtitle: 'app/src/main/java/com/eup/codeopsstudio/git',
    match: ['Git', 'UI', '.java'],
  });
  row({
    iconName: 'file',
    title: 'CloneTask.java',
    subtitle: 'app/src/main/java/com/eup/codeopsstudio/git/task',
    match: ['Clone', 'T', 'ask.java'],
  });

  y += 6;
  section('SYMBOLS', 1);
  row({
    iconName: 'branch',
    title: 'class CloneTask',
    subtitle: 'CloneTask.java:29 · implements GitTask<Repository>',
    match: ['Clone', 'T', 'ask'],
  });

  // Footer hint bar
  const footY = bodyY + bodyH - 40;
  card.push(line(cx + 12, footY, cx + cw - 12, footY, t.outlineVar, 1));
  const hint = (x, keys, label) => {
    let kx = x;
    let out = '';
    for (const k of keys) {
      out += keycap(kx, footY + 12, k, t, { size: 9 });
      kx += Math.max(20, k.length * 9 * 0.78 + 10) + 4;
    }
    out += text(kx + 2, footY + 24, label, { size: 10, fill: t.onSurfaceVar });
    return { out, end: kx + label.length * 5.6 + 14 };
  };
  let hx = cx + 16;
  for (const [keys, label] of [
    [['↑', '↓'], 'Navigate'],
    [['↵'], 'Open'],
    [['Tab'], 'Complete'],
  ]) {
    const r = hint(hx, keys, label);
    card.push(r.out);
    hx = r.end;
  }

  return bg + card.join('\n');
}

function welcome(t) {
  // light theme home dashboard
  let out = rect(0, 0, SCREEN_W, SCREEN_H, t.bg);
  out += statusBar(t, { darkText: true });
  // top bar
  out += icon('menu', 16, 44, 22, t.onSurface);
  out += text(SCREEN_W - 16, 60, 'Cooda', { size: 15, weight: 'bold', fill: t.onSurface, anchor: 'end' });
  out += icon('more', SCREEN_W - 44, 44, 20, t.onSurfaceVar);

  // Logo block
  const cx = SCREEN_W / 2;
  out += rect(cx - 38, 88, 76, 76, '#005BE4', 20);
  out += `<g transform="translate(${cx - 27.5} 99.5) scale(0.5)">
      <path d="M63,33.5 H43 A12.5,12.5 0 0,0 30.5,46 V62 A12.5,12.5 0 0,0 43,74.5 H63" fill="none" stroke="#FFFFFF" stroke-width="11" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M70,43 L80.5,54 L70,65" fill="none" stroke="#ADC6FF" stroke-width="8" stroke-linecap="round" stroke-linejoin="round"/>
    </g>`;
  out += text(cx, 200, 'Cooda', { size: 26, weight: 'bold', fill: t.onSurface, anchor: 'middle' });
  out += text(cx, 220, 'Code anywhere, anytime', { size: 12, fill: t.onSurfaceVar, anchor: 'middle' });

  // Search / palette entry
  out += rect(20, 240, SCREEN_W - 40, 48, t.sc, 14);
  out += icon('search', 34, 254, 20, t.onSurfaceVar);
  out += text(62, 269, 'Search files or run a command…', { size: 12.5, fill: t.onSurfaceVar });
  out += keycap(SCREEN_W - 68, 255, 'Ctrl K', t);

  // Quick action grid 2x2
  const cards = [
    ['plus', 'New project', 'Start from a template'],
    ['folder', 'Open folder', 'Browse local storage'],
    ['branch', 'Clone repository', 'Git over HTTPS or SSH'],
    ['download', 'Import ZIP', 'Extract into workspace'],
  ];
  let gx = 20;
  let gy = 304;
  const gw = (SCREEN_W - 40 - 10) / 2;
  cards.forEach(([ic, title, sub], i) => {
    const x = gx + (i % 2) * (gw + 10);
    const y = gy + Math.floor(i / 2) * 88;
    out += rect(x, y, gw, 78, t.scLowest, 14, `stroke="${t.outlineVar}" stroke-width="1"`);
    out += circle(x + 26, y + 26, 14, t.pContainer);
    out += icon(ic, x + 18, y + 18, 16, t.onPContainer);
    out += text(x + 14, y + 58, title, { size: 12.5, weight: 'bold', fill: t.onSurface });
    out += text(x + 14, y + 72, sub, { size: 9.5, fill: t.onSurfaceVar });
  });

  // Recents
  gy = 492;
  out += text(20, gy, 'RECENT PROJECTS', { size: 10.5, weight: 'bold', fill: t.onSurfaceVar, letter: 1.1 });
  out += text(SCREEN_W - 20, gy, 'See all', { size: 11, fill: t.primary, anchor: 'end' });
  const recents = [
    ['Cooda', 'Documents/Cooda', '2 min ago', 'java'],
    ['platform-samples', 'Documents/platform-samples', 'yesterday', 'kt'],
    ['blog-theme', 'Download/blog-theme', '3 days ago', 'css'],
    ['notes-api', 'Documents/notes-api', 'last week', 'py'],
  ];
  let ry = gy + 14;
  for (const [name, sub, when, ext] of recents) {
    out += rect(20, ry, SCREEN_W - 40, 64, t.scLowest, 14, `stroke="${t.outlineVar}" stroke-width="1"`);
    out += rect(32, ry + 12, 40, 40, t.sc, 10);
    out += text(52, ry + 37, ext, { size: 10.5, fill: t.primary, anchor: 'middle', family: MONO, weight: 'bold' });
    out += text(84, ry + 27, name, { size: 13, weight: 'bold', fill: t.onSurface });
    out += text(84, ry + 44, sub, { size: 10, fill: t.onSurfaceVar, family: MONO });
    out += text(SCREEN_W - 34, ry + 27, when, { size: 9.5, fill: t.onSurfaceVar, anchor: 'end' });
    out += icon('chevron-right', SCREEN_W - 42, ry + 36, 16, t.outline);
    ry += 72;
  }
  // Bottom nav-ish chip line
  out += text(cx, SCREEN_H - 46, 'Tip: long-press a project to pin, rename or remove it', {
    size: 10,
    fill: t.outline,
    anchor: 'middle',
  });
  return out;
}

function sourceControl(t) {
  let out = rect(0, 0, SCREEN_W, SCREEN_H, t.bg);
  out += statusBar(t);
  out += toolbar(t, { title: 'Source control', actions: ['search', 'more'] });

  // rail on left
  const railW = 54;
  out += rect(0, 86, railW, SCREEN_H - 86, t.scLowest);
  const railIcons = ['folder', 'branch', 'plugin', 'gear'];
  railIcons.forEach((ic, i) => {
    const y = 104 + i * 54;
    if (i === 1) {
      out += rect(9, y - 6, 36, 36, t.secContainer, 18);
      out += icon(ic, 17, y + 2, 20, t.onSecContainer);
    } else {
      out += icon(ic, 17, y + 2, 20, t.onSurfaceVar);
    }
  });

  const px = railW + 12;
  const pw = SCREEN_W - px - 12;

  // Repo header
  let y = 100;
  out += text(px, y, 'Cooda', { size: 15, weight: 'bold', fill: t.onSurface });
  out += text(px, y + 16, 'github.com/ojilon/Cooda', { size: 10, fill: t.onSurfaceVar, family: MONO });
  out += icon('download', px + pw - 22, y - 8, 20, t.onSurfaceVar);

  // Branch row
  y += 36;
  out += rect(px, y, pw, 40, t.sc, 12);
  out += icon('branch', px + 10, y + 9, 20, t.primary);
  out += text(px + 36, y + 25, 'main', { size: 13, fill: t.onSurface, family: MONO, weight: 'bold' });
  out += icon('chevron-down', px + 82, y + 12, 16, t.onSurfaceVar);
  out += pill(px + pw - 122, y + 11, '↑2', t.primary, t.secContainer, { size: 9.5 });
  out += pill(px + pw - 82, y + 11, '↓1', t.onSurfaceVar, t.scHighest, { size: 9.5 });

  // Commit box
  y += 52;
  out += rect(px, y, pw, 116, t.sc, 14, `stroke="${t.outlineVar}" stroke-width="1"`);
  out += text(px + 14, y + 24, 'Commit message', { size: 11, fill: t.outline });
  out += text(px + 14, y + 46, 'feat(ui): refresh source control panel', { size: 11.5, fill: t.onSurface, family: MONO });
  out += rect(px + 14, y + 58, 1.5, 16, t.primary);
  out += line(px + 12, y + 80, px + pw - 12, y + 80, t.outlineVar, 1);
  out += text(px + 14, y + 101, '2 files staged · 4 changed', { size: 10, fill: t.onSurfaceVar });
  out += rect(px + pw - 118, y + 82, 106, 28, t.primary, 14);
  out += text(px + pw - 65, y + 100, 'Commit all', { size: 10.5, fill: t.onPrimary, anchor: 'middle', weight: 'bold' });

  // Changes
  y += 132;
  out += text(px, y, 'CHANGES', { size: 10.5, weight: 'bold', fill: t.onSurfaceVar, letter: 1.1 });
  y += 10;
  const changes = [
    ['M', 'MainActivity.java', 'app/src/main/java/com/eup/codeopsstudio', '#E6A23C'],
    ['M', 'fragment_vsc.xml', 'app/src/main/res/layout', '#E6A23C'],
    ['A', 'ui/explore/vcs/SourceControlPanel.java', 'app/src/main/java/com/eup/codeopsstudio', '#7BC67E'],
    ['D', 'ui/explore/PlaceholderVcs.java', 'app/src/main/java/com/eup/codeopsstudio', '#E06C75'],
  ];
  for (const [status, name, pathStr, color] of changes) {
    out += rect(px, y, pw, 48, t.sc, 10);
    out += icon('file', px + 8, y + 14, 18, t.onSurfaceVar);
    out += text(px + 32, y + 21, name, { size: 11, fill: t.onSurface, family: MONO });
    out += text(px + 32, y + 36, pathStr, { size: 9, fill: t.onSurfaceVar, family: MONO });
    out += text(px + pw - 22, y + 29, status, { size: 12, fill: color, family: MONO, weight: 'bold', anchor: 'middle' });
    y += 52;
  }

  // History
  y += 6;
  out += text(px, y, 'HISTORY', { size: 10.5, weight: 'bold', fill: t.onSurfaceVar, letter: 1.1 });
  y += 8;
  const commits = [
    ['d4bd8e9', 'Native core: Odin mirrors of logic-core', '2 h ago'],
    ['56527bd', 'Deduplicate common packages', 'yesterday'],
    ['5c40ec6', 'Add pure-JVM logic-core module', '2 days ago'],
  ];
  for (const [hash, msg, when] of commits) {
    out += line(px + 9, y + 4, px + 9, y + 46, t.outlineVar, 1.5);
    out += circle(px + 9, y + 14, 4, t.primary);
    out += text(px + 24, y + 15, msg, { size: 11, fill: t.onSurface });
    out += text(px + 24, y + 31, `${hash} · ${when}`, { size: 9.5, fill: t.onSurfaceVar, family: MONO });
    y += 50;
  }

  // Bottom action bar (kept clear of the gesture area)
  const by = SCREEN_H - 94;
  out += rect(0, by, SCREEN_W, 64, t.scLow);
  out += rect(14, by + 10, 122, 42, t.primary, 21);
  out += icon('download', 28, by + 21, 20, t.onPrimary);
  out += text(54, by + 36, 'Fetch', { size: 12.5, weight: 'bold', fill: t.onPrimary });
  out += rect(146, by + 10, 122, 42, t.sc, 21, `stroke="${t.outlineVar}" stroke-width="1"`);
  out += icon('branch', 160, by + 21, 20, t.onSurfaceVar);
  out += text(186, by + 36, 'Pull', { size: 12.5, fill: t.onSurface });
  out += icon('plus', 304, by + 20, 22, t.onSurfaceVar);
  out += icon('more', 340, by + 20, 22, t.onSurfaceVar);
  return out;
}

function logs(t) {
  let out = rect(0, 0, SCREEN_W, SCREEN_H, t.bg);
  out += statusBar(t);
  out += toolbar(t, { title: 'IDE Logs', actions: ['search', 'copy', 'trash'] });

  // Filter chip row
  const chips = [
    ['All', '412', true],
    ['Error', '3', false],
    ['Warn', '11', false],
    ['Info', '96', false],
    ['Debug', '302', false],
  ];
  let x = 14;
  out += rect(0, 86, SCREEN_W, 46, t.surface);
  for (const [label, count, sel] of chips) {
    const w = label.length * 6.6 + count.length * 5.6 + 30;
    if (sel) {
      out += rect(x, 94, w, 30, t.secContainer, 15);
      out += text(x + 12, 114, label, { size: 11.5, fill: t.onSecContainer, weight: 'bold' });
      out += text(x + w - 10, 114, count, { size: 9.5, fill: t.onSecContainer, anchor: 'end', family: MONO });
    } else {
      out += rect(x, 94, w, 30, t.sc, 15, `stroke="${t.outlineVar}" stroke-width="1"`);
      out += text(x + 12, 114, label, { size: 11.5, fill: t.onSurfaceVar });
      out += text(x + w - 10, 114, count, { size: 9.5, fill: t.outline, anchor: 'end', family: MONO });
    }
    x += w + 6;
  }

  // Rows
  const rows = [
    { time: '12:04:31.512', level: 'ERROR', tag: 'CloneTask', msg: 'TransportException: cannot resolve host github.com' },
    { time: '12:04:31.516', level: 'ERROR', tag: 'CloneTask', msg: '  at org.eclipse.jgit.transport.TransportGitSsh.connect' },
    { time: '12:04:29.002', level: 'WARN', tag: 'ThemeManager', msg: 'Dynamic colour seed missing, falling back to #005BE4' },
    { time: '12:04:27.640', level: 'INFO', tag: 'PluginCoordinator', msg: 'Installing bundled plugin eruda.min.zip (152 KB)' },
    { time: '12:04:26.181', level: 'INFO', tag: 'LiveServer', msg: 'Serving /Documents/blog-theme on http://127.0.0.1:8080' },
    { time: '12:04:25.903', level: 'DEBUG', tag: 'FileTree', msg: 'Indexed 1,284 nodes in 38 ms (cache hit 71%)' },
    { time: '12:04:24.118', level: 'DEBUG', tag: 'BinaryClassifier', msg: 'eruda.min.js → text (entropy 5.41, no NUL)' },
    { time: '12:04:22.007', level: 'INFO', tag: 'MainActivity', msg: 'Restored 3 panes from persisted_cues.json' },
    { time: '12:04:21.922', level: 'DEBUG', tag: 'NativeBackend', msg: 'libcooda_native loaded (arm64-v8a, Odin core v0.1.0)' },
  ];
  const levelStyle = {
    ERROR: [t.error, '#4A1512'],
    WARN: ['#FFD48A', '#44341A'],
    INFO: [t.primary, '#1E355F'],
    DEBUG: ['#B7C0CC', t.scHighest],
  };
  let y = 146;
  for (const r of rows) {
    const [fg, bgc] = levelStyle[r.level];
    // row separator
    out += line(14, y, SCREEN_W - 14, y, t.outlineVar, 0.6, 'opacity="0.5"');
    // time
    out += text(14, y + 22, r.time, { size: 9.5, fill: t.outline, family: MONO });
    out += pill(84, y + 9, r.level, fg, bgc, { size: 8.5 });
    out += text(148, y + 22, r.tag, { size: 10.5, fill: t.primary, family: MONO, weight: 'bold' });
    out += text(14, y + 42, r.msg, { size: 10.5, fill: t.onSurface, family: MONO });
    // copy affordance on right is implied by header; keep rows clean
    y += 58;
    if (y > SCREEN_H - 150) break;
  }

  // Empty-state hint card (optional) at bottom
  const fy = SCREEN_H - 104;
  out += rect(12, fy, SCREEN_W - 24, 46, t.sc, 14);
  out += icon('filter', 26, fy + 13, 20, t.onSurfaceVar);
  out += text(54, fy + 20, 'Filter: ERROR + WARN · 14 entries', { size: 10.5, fill: t.onSurface });
  out += text(54, fy + 35, 'Long-press a row to copy · share crash report', { size: 9, fill: t.onSurfaceVar });
  out += rect(SCREEN_W - 108, fy + 11, 84, 24, t.secContainer, 12);
  out += text(SCREEN_W - 66, fy + 27, 'Copy all', { size: 10, fill: t.onSecContainer, anchor: 'middle', weight: 'bold' });
  return out;
}

function editorChrome(t) {
  let out = rect(0, 0, SCREEN_W, SCREEN_H, t.bg);
  out += statusBar(t);
  out += toolbar(t, {
    title: 'MainActivity.java',
    subtitle: 'platform-samples / app/src/main',
    actions: ['undo', 'redo', 'more'],
  });

  // Tab strip with active indicator
  const tabs = [
    ['Welcome', false],
    ['MainActivity.java', true],
    ['strings.xml', false],
    ['gradle.properties', false],
  ];
  let tx = 0;
  const tabY = 86;
  out += rect(0, tabY, SCREEN_W, 42, t.scLow);
  for (const [label, active] of tabs) {
    const w = label.length * 6.6 + 58;
    if (tx + w > SCREEN_W) break;
    if (active) {
      out += rect(tx + 4, tabY + 4, w - 8, 34, t.scHigh, 10);
      out += rect(tx + 10, tabY + 40, w - 20, 2.5, t.primary, 1.5);
      out += icon('file', tx + 12, tabY + 13, 16, t.primary);
      out += text(tx + 32, tabY + 26, label, { size: 10.5, fill: t.onSurface, family: MONO, weight: 'bold' });
      out += icon('close', tx + w - 28, tabY + 15, 14, t.onSurfaceVar);
    } else {
      out += icon('file', tx + 12, tabY + 13, 16, t.outline);
      out += text(tx + 32, tabY + 26, label, { size: 10.5, fill: t.onSurfaceVar, family: MONO });
      out += icon('close', tx + w - 28, tabY + 15, 14, t.outlineVar);
    }
    tx += w;
  }

  // Breadcrumb bar
  const bcY = 128;
  out += rect(0, bcY, SCREEN_W, 30, t.scLowest);
  let bx = 12;
  for (const part of ['app', 'java', 'com', 'eup', 'codeopsstudio', 'MainActivity.java']) {
    out += text(bx, bcY + 19, part, { size: 10, fill: part.endsWith('.java') ? t.onSurface : t.onSurfaceVar, family: MONO });
    bx += part.length * 6.1 + 8;
    if (part !== 'MainActivity.java') {
      out += icon('chevron-right', bx - 4, bcY + 8, 12, t.outline);
      bx += 10;
    }
  }

  // Code area
  const codeTop = 158;
  const lineH = 19;
  out += rect(0, codeTop, SCREEN_W, SCREEN_H - codeTop - 110, CODE.bg);
  // current line highlight for line 4 (index 3)
  const activeLine = 4;
  out += rect(0, codeTop + (activeLine - 1) * lineH, SCREEN_W, lineH, CODE.lineHighlight);

  const code = [
    [{ t: 'package com.eup.codeopsstudio;', c: CODE.fg }],
    [{ t: '', c: CODE.fg }],
    [{ t: 'import android.os.Bundle;', c: CODE.fg }],
    [{ t: 'import ', c: CODE.keyword }, { t: 'androidx.appcompat.app.', c: CODE.fg }, { t: 'AppCompatActivity', c: CODE.type }, { t: ';', c: CODE.punct }],
    [{ t: '', c: CODE.fg }],
    [{ t: 'public class ', c: CODE.keyword }, { t: 'MainActivity', c: CODE.type }, { t: ' extends ', c: CODE.keyword }, { t: 'AppCompatActivity', c: CODE.type }, { t: ' {', c: CODE.punct }],
    [{ t: '  private static final String ', c: CODE.keyword }, { t: 'TAG', c: CODE.constant }, { t: ' = ', c: CODE.punct }, { t: '"MainActivity"', c: CODE.string }, { t: ';', c: CODE.punct }],
    [{ t: '  private ActivityMainBinding binding;', c: CODE.fg }],
    [{ t: '', c: CODE.fg }],
    [{ t: '  @Override', c: CODE.annotation }],
    [{ t: '  protected void ', c: CODE.keyword }, { t: 'onCreate', c: CODE.method }, { t: '(', c: CODE.punct }, { t: 'Bundle', c: CODE.type }, { t: ' state) {', c: CODE.fg }],
    [{ t: '    super.', c: CODE.keyword }, { t: 'onCreate', c: CODE.method }, { t: '(state);', c: CODE.fg }],
    [{ t: '    binding = ActivityMainBinding.', c: CODE.fg }, { t: 'inflate', c: CODE.method }, { t: '(', c: CODE.punct }],
    [{ t: '        getLayoutInflater());', c: CODE.fg }],
    [{ t: '    setContentView(binding.', c: CODE.fg }, { t: 'getRoot', c: CODE.method }, { t: '());', c: CODE.punct }],
    [{ t: '    // Observe the open-project state', c: CODE.comment, i: true }],
    [{ t: '    model.', c: CODE.fg }, { t: 'getProject', c: CODE.method }, { t: '().', c: CODE.punct }, { t: 'observe', c: CODE.method }, { t: '(', c: CODE.punct }, { t: 'this', c: CODE.keyword }, { t: ', ', c: CODE.fg }, { t: 'this::onProject', c: CODE.method }, { t: ');', c: CODE.punct }],
    [{ t: '  }', c: CODE.punct }],
    [{ t: '}', c: CODE.punct }],
  ];
  const gutterW = 42;
  out += rect(0, codeTop, gutterW, SCREEN_H - codeTop - 110, CODE.bg);
  code.forEach((parts, i) => {
    const y = codeTop + i * lineH + 13.5;
    const ln = String(i + 1);
    out += text(gutterW - 8, y, ln, { size: 9.5, fill: i + 1 === activeLine ? CODE.lineNumberCurrent : CODE.lineNumber, family: MONO, anchor: 'end' });
    out += spans(gutterW + 8, y, parts, { size: 10.5 });
  });

  // Quick symbol row
  const symY = SCREEN_H - 110;
  out += rect(0, symY, SCREEN_W, 40, t.sc);
  const syms = ['TAB', '(', ')', '{', '}', '[', ']', ';', '"'];
  let sx = 12;
  for (const s of syms) {
    const w = Math.max(34, s.length * 8.2 + 18);
    out += rect(sx, symY + 6, w, 28, t.scHigh, 8);
    out += text(sx + w / 2, symY + 24, s, { size: 11, fill: t.onSurface, anchor: 'middle', family: MONO });
    sx += w + 5;
  }

  // PROPOSED status bar
  const sbY = SCREEN_H - 70;
  out += rect(0, sbY, SCREEN_W, 30, t.scHigh);
  out += line(0, sbY + 0.5, SCREEN_W, sbY + 0.5, t.outlineVar, 1);
  let stx = 12;
  const statusItems = [
    ['Ln 4, Col 18', t.onSurface],
    ['Spaces: 2', t.onSurfaceVar],
    ['UTF-8', t.onSurfaceVar],
    ['LF', t.onSurfaceVar],
    ['Java', t.onSurfaceVar],
  ];
  for (const [label, color] of statusItems) {
    out += text(stx, sbY + 19.5, label, { size: 9.5, fill: color, family: MONO });
    stx += label.length * 5.8 + 12;
  }
  out += icon('branch', SCREEN_W - 46, sbY + 6, 16, t.primary);
  out += text(SCREEN_W - 26, sbY + 19.5, '2', { size: 9.5, fill: t.primary, family: MONO, weight: 'bold' });

  // Nav bar
  const navY = SCREEN_H - 40;
  out += rect(0, navY, SCREEN_W, 40, t.scHigh);
  out += line(SCREEN_W / 2 - 48, navY + 20, SCREEN_W / 2 + 48, navY + 20, t.onSurface, 3.5, 'opacity="0.75"');
  return out;
}

function inlineNav(t) {
  // gesture pill area for concepts that fill the screen
  const y = SCREEN_H - 26;
  return line(SCREEN_W / 2 - 46, y, SCREEN_W / 2 + 46, y, t.onSurface, 3, 'opacity="0.6"');
}

// ---------------------------------------------------------------------------
// Render
// ---------------------------------------------------------------------------

const CONCEPTS = [
  {
    file: 'ui-command-palette.png',
    title: 'Concept · Command palette',
    subtitle: 'Prefix chips, grouped results, match highlighting and keycap hints',
    light: false,
    build: (t) => commandPalette(t) + inlineNav(t),
  },
  {
    file: 'ui-source-control.png',
    title: 'Concept · Source control panel',
    subtitle: 'Replaces the placeholder VersionSourceControlFragment layout',
    light: false,
    build: (t) => sourceControl(t) + inlineNav(t),
  },
  {
    file: 'ui-logs-panel.png',
    title: 'Concept · IDE logs panel',
    subtitle: 'Level filter chips, structured rows and quick copy/export actions',
    light: false,
    build: (t) => logs(t) + inlineNav(t),
  },
  {
    file: 'ui-editor-chrome.png',
    title: 'Concept · Editor chrome + status bar',
    subtitle: 'Active tab indicator, breadcrumb and a proposed Ln/Col · encoding status bar',
    light: false,
    build: (t) => editorChrome(t),
  },
  {
    file: 'ui-welcome-home.png',
    title: 'Concept · Welcome / home (light theme)',
    subtitle: 'Brand mark, palette entry point, quick actions and recent projects',
    light: true,
    build: (t) => welcome(t) + inlineNav(t),
  },
];

async function main() {
  fs.mkdirSync(OUT_DIR, { recursive: true });
  for (const c of CONCEPTS) {
    const t = c.light ? LIGHT : DARK;
    const svg = phoneFrame(c.build(t), {
      title: c.title,
      subtitle: c.subtitle,
      light: c.light,
      bg: c.light ? '#EEF2F8' : '#0F1115',
    });
    const png = await sharp(svg, { density: 144 }).png().toBuffer();
    const target = path.join(OUT_DIR, c.file);
    fs.writeFileSync(target, png);
    console.log('wrote', path.relative(ROOT, target));
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
