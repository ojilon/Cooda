# `palette/ui/` — palette view layer (suggested new package)

**Status: proposed — nothing here is compiled, nothing in the app is changed
yet.** This file only exists so the suggested paths are obvious from the tree.
The concept image is
[`docs/suggestions/assets/ui-command-palette.png`](../../../../../../../../../docs/suggestions/assets/ui-command-palette.png);
the overview is [`docs/suggestions/08-ui-refresh.md`](../../../../../../../../../docs/suggestions/08-ui-refresh.md).

`palette/` currently mixes three concerns inside `CommandPaletteDialog`
(search field, keyboard handling, RecyclerView setup) while the providers in
`palette/providers/` and `palette/registry/` own the data. The view layer that
the mockup needs — prefix chips, grouped results, keycap footer — does not
exist. These are the files it would add:

| File | Purpose |
| --- | --- |
| `PalettePrefix.java` | the five query modes (`>`, `@`, `@syntax`, `:`, `?`) as an enum |
| `PaletteChipsBinder.java` | binds a `ChipGroup` to the search `EditText` (prefix in/out, caret safe) |
| `PaletteResultStyle.java` | resolves tag → colour pair and keycap text for one item |
| `view_palette_prefix_chips.xml` | the chip row from the mockup |
| `item_palette_command.xml` | replacement row: leading glyph, title/subtitle, tag pill, keycap |
| `palette_keycap.xml` | updated keycap background (4 dp, outline, `?attr/colorOutline`) |

Provider behaviour (`PaletteProvider` seeds, trie usage, `ENTER` handling) is
covered by [`docs/suggestions/03-command-palette.md`](../../../../../../../../../docs/suggestions/03-command-palette.md);
this note is only about the *view*.

## 1. The five prefixes as data

The dialog already special-cases the prefixes in three places (the registry's
longest-prefix match, `showLanguagePicker()`, and the jump-to-line entry at
`CodeEditorPane:962`). One enum keeps the chip row and the text field honest:

```java
package com.eup.codeopsstudio.palette.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.eup.codeopsstudio.R;

/** A palette query mode: the leading token the user types and its hint. */
public enum PalettePrefix {
  ACTIONS('>', "", R.string.palette_chip_actions, R.string.palette_hint_actions),
  SYMBOLS('@', "", R.string.palette_chip_symbols, R.string.palette_hint_symbols),
  SYNTAX('@', "syntax ", R.string.palette_chip_syntax, R.string.palette_hint_syntax),
  LINE(':', "", R.string.palette_chip_line, R.string.palette_hint_line),
  HELP('?', "", R.string.palette_chip_help, R.string.palette_hint_help);

  private final char marker;
  private final String tail;
  @StringRes private final int labelRes;
  @StringRes private final int hintRes;

  PalettePrefix(char marker, String tail, @StringRes int labelRes, @StringRes int hintRes) {
    this.marker = marker;
    this.tail = tail;
    this.labelRes = labelRes;
    this.hintRes = hintRes;
  }

  /** The exact token a chip inserts, e.g. {@code "> "} or {@code "@syntax "}. */
  @NonNull
  public String token() {
    return marker + tail + " ";
  }

  @StringRes public int labelRes() { return labelRes; }
  @StringRes public int hintRes() { return hintRes; }

  /**
   * Longest prefix that matches {@code query}, or {@code null}. Order matters:
   * {@code @syntax} must win over {@code @}.
   */
  @Nullable
  public static PalettePrefix match(@NonNull String query) {
    PalettePrefix best = null;
    for (PalettePrefix p : values()) {
      if (query.startsWith(p.token()) || query.equals(p.token().trim())) {
        if (best == null || p.token().length() > best.token().length()) best = p;
      }
    }
    return best;
  }
}
```

Strings (add to `app/src/main/res/values/strings.xml`, one hint each):

```xml
<string name="palette_chip_actions">actions</string>
<string name="palette_chip_symbols">symbols</string>
<string name="palette_chip_syntax">syntax</string>
<string name="palette_chip_line">line</string>
<string name="palette_chip_help">help</string>
<string name="palette_hint_actions">Run a command or open a file</string>
<string name="palette_hint_symbols">Go to a symbol in the current file</string>
<string name="palette_hint_syntax">Set the language of the current editor</string>
<string name="palette_hint_line">Jump to a line, e.g. :42</string>
<string name="palette_hint_help">Show the query syntax</string>
```

## 2. The chip row

`view_palette_prefix_chips.xml` — single-line, horizontally scrollable, no
ripple clipping. Colours come from the M3 roles already used by the theme, so
light/dark/night and the `sw600dp` variant need no extra files.

```xml
<?xml version="1.0" encoding="utf-8"?>
<HorizontalScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:clipToPadding="false"
    android:paddingHorizontal="12dp"
    android:paddingVertical="8dp"
    android:scrollbars="none">

    <com.google.android.material.chip.ChipGroup
        android:id="@+id/palette_prefix_group"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:chipSpacingHorizontal="6dp"
        app:selectionRequired="false"
        app:singleLine="true"
        app:singleSelection="true">

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_actions"
            style="@style/Widget.Material3.Chip.Suggestion"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:checkable="true"
            android:text="> actions"
            app:chipIcon="@drawable/ic_codeopsstudio"
            app:chipIconVisible="true" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_symbols"
            style="@style/Widget.Material3.Chip.Suggestion"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:checkable="true"
            android:text="@symbols" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_syntax"
            style="@style/Widget.Material3.Chip.Suggestion"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:checkable="true"
            android:text="@syntax" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_line"
            style="@style/Widget.Material3.Chip.Suggestion"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:checkable="true"
            android:text=": line" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_help"
            style="@style/Widget.Material3.Chip.Suggestion"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:checkable="true"
            android:text="? help" />
    </com.google.android.material.chip.ChipGroup>
</HorizontalScrollView>
```

In `dialog_command_palette.xml` this goes **between** `etSearch` and the
`MaterialDivider` (constraint the divider to `@id/palette_prefix_chips`). Keep
the existing `MaterialCardView`/`tilSearch` wrapper and corner radius; the
mockup only changes the insets.

## 3. Binding the chips to the field

The chips must not steal focus (keyboard stays up) and must not fight the user
when they type a prefix by hand, so the binder only ever rewrites the *leading
token* and puts the caret at the end:

```java
package com.eup.codeopsstudio.palette.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.EnumMap;
import java.util.Map;

/** Keeps a {@link ChipGroup} and the palette's query field in sync. */
public final class PaletteChipsBinder implements TextWatcher {

  private final EditText field;
  private final ChipGroup group;
  private final Map<PalettePrefix, Chip> chips = new EnumMap<>(PalettePrefix.class);
  private boolean updating;

  public PaletteChipsBinder(@NonNull EditText field, @NonNull ChipGroup group,
                            @NonNull Map<Integer, PalettePrefix> idToPrefix) {
    this.field = field;
    this.group = group;
    idToPrefix.forEach((id, prefix) -> {
      Chip chip = group.findViewById(id);
      if (chip == null) return;
      chips.put(prefix, chip);
      chip.setFocusable(false);           // keep the IME attached to the field
      chip.setOnClickListener(v -> apply(prefix));
    });
    field.addTextChangedListener(this);
  }

  private void apply(@NonNull PalettePrefix prefix) {
    CharSequence current = field.getText();
    String text = current == null ? "" : current.toString();
    PalettePrefix existing = PalettePrefix.match(text);
    int strip = existing == null ? 0 : existing.token().length();
    String rest = text.substring(Math.min(strip, text.length()));

    updating = true;
    field.setText(prefix.token() + rest);
    field.setSelection(field.getText() == null ? 0 : field.getText().length());
    updating = false;
  }

  /** Called by the dialog after a scoped instance supplies a hidden prefix. */
  public void syncChipsOnly(@Nullable String query) {
    PalettePrefix match = query == null ? null : PalettePrefix.match(query);
    updating = true;
    group.clearCheck();
    Chip chip = match == null ? null : chips.get(match);
    if (chip != null) chip.setChecked(true);
    updating = false;
  }

  @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

  @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }

  @Override public void afterTextChanged(Editable s) {
    if (!updating) syncChipsOnly(s == null ? null : s.toString());
  }

  public void release() {
    field.removeTextChangedListener(this);
  }
}
```

Wiring in `CommandPaletteDialog` (suggested edit, not applied) — after the
existing `configSearch()` call:

```java
// field: private PaletteChipsBinder chipsBinder;
Map<Integer, PalettePrefix> ids = new HashMap<>();
ids.put(R.id.chip_actions, PalettePrefix.ACTIONS);
ids.put(R.id.chip_symbols, PalettePrefix.SYMBOLS);
ids.put(R.id.chip_syntax, PalettePrefix.SYNTAX);
ids.put(R.id.chip_line, PalettePrefix.LINE);
ids.put(R.id.chip_help, PalettePrefix.HELP);
chipsBinder = new PaletteChipsBinder(binding.etSearch, binding.palettePrefixGroup, ids);
chipsBinder.syncChipsOnly(hiddenPrefix + (hiddenPrefix.isEmpty() ? "" : " "));
```

and `chipsBinder.release()` in `onDestroyView()`.

## 4. Result rows: tag pill + keycap

`item_palette_command.xml` keeps the ids `tvTitle`, `tvSubtitle`, `tvTag`,
`tvShortcut` used by `PaletteAdapter`, but moves the tag and the shortcut into
the trailing cluster so long titles keep the full width:

```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:background="@drawable/ripple_item"
    android:gravity="center_vertical"
    android:minHeight="48dp"
    android:orientation="horizontal"
    android:paddingHorizontal="16dp"
    android:paddingVertical="8dp">

    <TextView
        android:id="@+id/tvTagGlyph"
        android:layout_width="20dp"
        android:layout_height="wrap_content"
        android:fontFamily="monospace"
        android:gravity="center"
        android:text="@"
        android:textColor="?attr/colorOnSurfaceVariant"
        android:textSize="12sp" />

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginStart="12dp"
        android:layout_weight="1"
        android:orientation="vertical">

        <TextView
            android:id="@+id/tvTitle"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:textColor="?attr/colorOnSurface"
            android:textSize="14sp" />

        <TextView
            android:id="@+id/tvSubtitle"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:ellipsize="end"
            android:maxLines="1"
            android:textColor="?attr/colorOnSurfaceVariant"
            android:textSize="12sp" />
    </LinearLayout>

    <TextView
        android:id="@+id/tvTag"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="8dp"
        android:background="@drawable/palette_tag_pill"
        android:paddingHorizontal="6dp"
        android:paddingVertical="1dp"
        android:textColor="?attr/colorOnSurfaceVariant"
        android:textSize="10sp"
        android:textAllCaps="true"
        android:letterSpacing="0.06" />

    <TextView
        android:id="@+id/tvShortcut"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="8dp"
        android:background="@drawable/palette_keycap"
        android:fontFamily="monospace"
        android:paddingHorizontal="6dp"
        android:paddingVertical="2dp"
        android:textSize="11sp" />
</LinearLayout>
```

`palette_tag_pill.xml` (new):

```xml
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="?attr/colorSurfaceContainerHighest" />
    <corners android:radius="4dp" />
</shape>
```

`palette_keycap.xml` (replace the hard-coded `#15808080` fills so the keycap
follows light/dark automatically):

```xml
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="?attr/colorSurfaceContainerHighest" />
    <corners android:radius="4dp" />
    <stroke android:width="1dp" android:color="?attr/colorOutlineVariant" />
</shape>
```

`palette_tag_pill.xml` uses a `?attr/` colour inside a `<shape>`, which needs
API 21+ (`minSdk` is 26, so fine); the `drawable/` variant is preferred over
`drawable-night/` because M3 theme attrs already flip.

## 5. What not to touch here

- `PaletteAdapter`'s selection model, `PaletteRegistry.search()` and the
  provider seeds are covered by doc 03 — the mockup does not change them.
- `dialog_command_palette.xml` keeps `etSearch`, `divider`, `recyclerView` ids:
  `CommandPaletteDialog` looks them up directly and `CodeEditorPane`
  (`:962`, `:1210`) drives the scoped instances.
- Keyboard handling has two real bugs (`KEYCODE_ENTER | KEYCODE_NUMPAD_ENTER`
  is a bitwise OR, and `performSearch` resets the selection on every
  keystroke). Do not paper over them from the UI layer; they belong in the
  `CommandPaletteDialog` fix described in doc 03 §5.
