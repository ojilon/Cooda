# `ui/editor/code/status/` — editor status bar (suggested new package)

**Status: proposed — snippets only, nothing compiled, no app code changed.**
Concept image:
[`docs/suggestions/assets/ui-editor-chrome.png`](../../../../../../../../../../../docs/suggestions/assets/ui-editor-chrome.png) ·
overview: [`docs/suggestions/08-ui-refresh.md`](../../../../../../../../../../../docs/suggestions/08-ui-refresh.md).

The editor currently tells you nothing about the caret or the file's encoding
while you type. The only diagnostics are `showStatistics()` (a modal dialog
that prints *"Line Separator"*) and `searchManager.updatePositionText()`, which
puts the **match count / selected text** into the search panel — not a
position. The mockup adds one 24 dp strip under the editor:

```
Ln 4, Col 18 · Spaces: 2 · UTF-8 · LF · Java
```

| File | Purpose |
| --- | --- |
| `EditorStatusBar.java` | binds the strip to one `CodeEditorPane`, throttles caret updates |
| `StatusSegment.java` | the five segments and what a tap does |
| `Eol.java` | end-of-line detection (**suggested for `logic-core`**, see §4) |
| `view_editor_status_bar.xml` | the strip itself |

## 1. What the numbers come from

| Segment | Source today | Needs |
| --- | --- | --- |
| `Ln/Col` | `binding.editor.getCursor().getLeftLine()/getLeftColumn()` (raw `TinyCodeEditor` positions, both 0-based) | a `SelectionChangeEvent` subscription |
| `Spaces: 2` | `PreferencesUtils.useTabIndentation()`, `PreferencesUtils.getTabSize(default)` | `getTabSize()` is keyed on `KEY_CODE_EDITOR_TAB_SIZE` |
| `UTF-8` | `CodeEditorPane.currentCharset` — **private, no getter** | one new getter, or `EncodingDetector.detectFileEncoding(bufferSize, file)` |
| `LF` | nothing: `showStatistics()` reports `System.lineSeparator()`, i.e. the *device's* EOL, not the file's | real detection (§4) |
| `Java` | `CodeEditorPane.fileScope` — **private, no getter**; `LanguageInfoProvider` results at `:915` | one new getter |

Both private fields need a read-only accessor. That is the only change to an
already-modernised file, and it is additive:

```java
// CodeEditorPane.java — suggested additions
@NonNull
public Charset getCurrentCharset() {
    return currentCharset;
}

/** TextMate scope of the loaded language, e.g. {@code source.java}; may be null. */
@Nullable
public String getFileScope() {
    return fileScope;
}
```

## 2. Segment model

```java
package com.eup.codeopsstudio.ui.editor.code.status;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.eup.codeopsstudio.ui.editor.code.CodeEditorPane;

/** The five status segments, in display order, and their tap actions. */
public enum StatusSegment {
  POSITION(R.id.status_position),
  INDENT(R.id.status_indent),
  ENCODING(R.id.status_encoding),
  EOL(R.id.status_eol),
  LANGUAGE(R.id.status_language);

  private final int viewId;

  StatusSegment(int viewId) {
    this.viewId = viewId;
  }

  public int viewId() {
    return viewId;
  }

  /**
   * Routes a tap to an editor action that already exists, so the strip adds no
   * commands of its own.
   */
  public void onClick(@NonNull CodeEditorPane pane) {
    switch (this) {
      case POSITION: pane.doJumpToLine(); break;                       // ":42" palette
      case ENCODING: pane.showCharsetSelectionDialog(); break;
      case LANGUAGE: pane.showLanguagePicker(); break;
      case INDENT:
      case EOL:
        // Handled in EditorStatusBar: both open a small MaterialAlertDialogBuilder
        // with radio items (indent: tabs / 2 / 4 / 8; EOL: LF / CRLF).
        break;
    }
  }
}
```

`showLanguagePicker()` is currently an internal entry point behind the
`@syntax` palette scope (`CodeEditorPane:1210`). If it is not public, make it
public instead of duplicating the `CommandPaletteDialog.newScopedInstance(this,
"@syntax ", "language_picker_palette")` call in the strip.

## 3. The view

`view_editor_status_bar.xml` — one `TextView` per segment, monospace 11 sp,
`?attr/colorOnSurfaceVariant`, 4 dp horizontal padding, ripple via
`?attr/selectableItemBackgroundBorderless`:

```xml
<HorizontalScrollView
    android:layout_width="match_parent"
    android:layout_height="24dp"
    android:background="?attr/colorSurfaceContainer"
    android:clipToPadding="false"
    android:fillViewport="true"
    android:scrollbars="none">

    <LinearLayout
        android:layout_width="wrap_content"
        android:layout_height="match_parent"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingHorizontal="8dp">

        <TextView
            android:id="@+id/status_position"
            style="@style/Widget.Cooda.StatusSegment"
            tools:text="Ln 4, Col 18" />

        <TextView
            android:id="@+id/status_indent"
            style="@style/Widget.Cooda.StatusSegment"
            tools:text="Spaces: 2" />

        <TextView
            android:id="@+id/status_encoding"
            style="@style/Widget.Cooda.StatusSegment"
            tools:text="UTF-8" />

        <TextView
            android:id="@+id/status_eol"
            style="@style/Widget.Cooda.StatusSegment"
            tools:text="LF" />

        <TextView
            android:id="@+id/status_language"
            style="@style/Widget.Cooda.StatusSegment"
            tools:text="Java" />
    </LinearLayout>
</HorizontalScrollView>
```

and once in `values/styles.xml` (keeps the five rows above from repeating 40
lines of attributes):

```xml
<style name="Widget.Cooda.StatusSegment" parent="">
    <item name="android:layout_width">wrap_content</item>
    <item name="android:layout_height">match_parent</item>
    <item name="android:gravity">center_vertical</item>
    <item name="android:background">?attr/selectableItemBackgroundBorderless</item>
    <item name="android:fontFamily">monospace</item>
    <item name="android:paddingHorizontal">4dp</item>
    <item name="android:textColor">?attr/colorOnSurfaceVariant</item>
    <item name="android:textSize">11sp</item>
</style>
```

The separators (`·`) are part of each label rather than a divider view: they
scroll with the segment on narrow screens and cost nothing when a segment is
hidden.

## 4. Real end-of-line detection

`showStatistics()` reports `System.lineSeparator()`, which is `\n` on Android
whatever the file uses — so CRLF files are reported as LF. A 4 KiB head scan
is enough and belongs in the pure module:

```java
// modules/logic-core/src/main/java/com/github/ojilon/cooda/logic/text/Eol.java
package com.github.ojilon.cooda.logic.text;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Detects a text file's dominant line ending without loading the file. */
public enum Eol {
  LF("LF", "\n"),
  CRLF("CRLF", "\r\n"),
  CR("CR", "\r"),
  UNKNOWN("?", System.lineSeparator());

  private static final int SAMPLE_BYTES = 4096;

  private final String label;
  private final String sequence;

  Eol(String label, String sequence) {
    this.label = label;
    this.sequence = sequence;
  }

  public String label() { return label; }
  public String sequence() { return sequence; }

  /** Reads at most {@value #SAMPLE_BYTES} bytes; first line ending wins. */
  public static Eol detect(Path file) {
    byte[] buf = new byte[SAMPLE_BYTES];
    int read;
    try (InputStream in = Files.newInputStream(file)) {
      read = in.readNBytes(buf, 0, buf.length);
    } catch (IOException e) {
      return UNKNOWN;
    }
    for (int i = 0; i < read; i++) {
      if (buf[i] == '\n') return i > 0 && buf[i - 1] == '\r' ? CRLF : LF;
      if (buf[i] == '\r') return i + 1 < read && buf[i + 1] == '\n' ? CRLF : CR;
    }
    return UNKNOWN;   // single-line or empty file: nothing to detect
  }
}
```

`UNKNOWN` deliberately falls back to the platform separator, so the status bar
still shows something for an untitled buffer.

## 5. Binding

```java
package com.eup.codeopsstudio.ui.editor.code.status;

import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.eup.codeopsstudio.R;
import com.eup.codeopsstudio.common.util.PreferencesUtils;
import com.eup.codeopsstudio.editor.event.SelectionChangeEvent;
import com.eup.codeopsstudio.ui.editor.code.CodeEditorPane;
import com.github.ojilon.cooda.logic.text.Eol;
import java.io.File;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** One editor's status strip. Updates the caret part at most every 80 ms. */
public final class EditorStatusBar {

  private static final long CARET_THROTTLE_MS = 80;

  private final View root;
  private final Map<StatusSegment, TextView> views = new EnumMap<>(StatusSegment.class);
  private CodeEditorPane pane;
  private long lastCaretUpdate;
  private Eol eol = Eol.UNKNOWN;

  public EditorStatusBar(@NonNull View root) {
    this.root = root;
    for (StatusSegment s : StatusSegment.values()) {
      TextView tv = root.findViewById(s.viewId());
      if (tv == null) continue;
      views.put(s, tv);
      tv.setOnClickListener(v -> onSegmentClick(s));
    }
  }

  /** Called when a pane is attached to the window. */
  public void bind(@NonNull CodeEditorPane pane) {
    this.pane = pane;
    File file = pane.getFile();
    eol = file != null && file.isFile() ? Eol.detect(file.toPath()) : Eol.UNKNOWN;
    setText(StatusSegment.ENCODING, pane.getCurrentCharset().displayName());
    setText(StatusSegment.EOL, eol.label());
    setText(StatusSegment.INDENT,
        PreferencesUtils.useTabIndentation()
            ? "Tab: " + PreferencesUtils.getTabSize(4)
            : "Spaces: " + PreferencesUtils.getTabSize(2));
    setText(StatusSegment.LANGUAGE, languageLabel(pane.getFileScope()));
    pane.getEditor().subscribeEvent(SelectionChangeEvent.class,
        (event, data) -> updateCaretThrottled());
    updateCaret();
  }

  private void updateCaretThrottled() {
    long now = System.currentTimeMillis();
    if (now - lastCaretUpdate < CARET_THROTTLE_MS) return;
    lastCaretUpdate = now;
    updateCaret();
  }

  private void updateCaret() {
    if (pane == null) return;
    var cursor = pane.getEditor().getCursor();
    setText(StatusSegment.POSITION,
        String.format(Locale.ROOT, "Ln %d, Col %d",
            cursor.getLeftLine() + 1, cursor.getLeftColumn() + 1));
  }

  private void onSegmentClick(@NonNull StatusSegment segment) {
    if (pane == null) return;
    segment.onClick(pane);      // handles POSITION / ENCODING / LANGUAGE
  }

  private void setText(@NonNull StatusSegment segment, @Nullable CharSequence text) {
    TextView tv = views.get(segment);
    if (tv == null) return;
    boolean empty = TextUtils.isEmpty(text);
    tv.setVisibility(empty ? View.GONE : View.VISIBLE);
    if (!empty) tv.setText(text);
  }

  /** {@code source.java} → {@code Java}; unknown scopes fall back to the extension. */
  @NonNull
  private static String languageLabel(@Nullable String scope) {
    if (scope == null || scope.isEmpty()) return "Plain text";
    int dot = scope.lastIndexOf('.');
    String tail = dot < 0 ? scope : scope.substring(dot + 1);
    return tail.isEmpty() ? scope : Character.toUpperCase(tail.charAt(0)) + tail.substring(1);
  }
}
```

Two details that matter for correctness:

- `SelectionChangeEvent` fires on **every** text modification too (see the
  `CAUSE_TEXT_MODIFICATION` guard in `CodeEditorPane:1076`). Throttling at
  80 ms is cheaper than filtering by cause and keeps the caret live while
  typing; do not `postDelayed` per event or you queue thousands of runnables.
- Unsubscribe on `onDestroyView`. The editor's event bus outlives the fragment
  view in the current `Pane` lifecycle, so a stale `TextView` reference here is
  a real leak (same class of bug as the `logListener` in `MainFragment`).

## 6. Layout hookup

`layout_code_editor.xml` is a `RelativeLayout` whose editor sits in a vertical
`LinearLayout` with `layout_weight="1"`, followed by the `search_panel`
include. Add the strip as the **last** child of that `LinearLayout`:

```xml
<include
    android:id="@+id/editor_status_bar"
    layout="@layout/view_editor_status_bar"
    android:layout_width="match_parent"
    android:layout_height="24dp" />
```

and in `CodeEditorPane.onCreateView()`:

```java
statusBar = new EditorStatusBar(binding.editorStatusBar);
// after loadEditorLanguage(...) resolves the scope:
statusBar.bind(this);
```

The strip is intentionally *inside* the pane, not in `fragment_main_content`:
each `CodeEditorPane` tab has its own file, charset and language, so a global
strip would show the wrong numbers for every tab but the focused one.
