# `logger/ui/` — IDE log panel view layer (suggested new package)

**Status: proposed — snippets only, nothing compiled, no app code changed.**
Concept image:
[`docs/suggestions/assets/ui-logs-panel.png`](../../../../../../../../../docs/suggestions/assets/ui-logs-panel.png) ·
overview: [`docs/suggestions/08-ui-refresh.md`](../../../../../../../../../docs/suggestions/08-ui-refresh.md).

Today the panel is three small pieces: `IdeLogsFragment` (flipper + FAB),
`LogAdapter` (one 12 sp monospace `TextView` per row) and `Logger`
(hard-coded `int` colours, `0xFFFF0000` for errors). `MainFragment:220`
forwards `ILog` listener strings into `MainViewModel.getIDELogs()` /
`getBUILDLogs()` as `LogModel` objects. The mockup turns that flat text into
filterable, structured rows:

| File | Purpose |
| --- | --- |
| `LogLevelFilter.java` | which `Level`s a chip shows, plus live counts |
| `LogFilterBar.java` | binds a `ChipGroup` + counts to a `List<LogModel>` source |
| `LogRowBinder.java` | renders one `LogModel`/`LogEntry` into `item_log_entry.xml` |
| `view_log_filter_chips.xml` | the `All 412 / Error 3 / Warn 11 / Info 96 / Debug 302` row |
| `item_log_entry.xml` | level pill, timestamp, tag, multi-line message, expandable trace |
| `res/color/log_level_*.xml` | theme-aware level colours replacing the `int`s in `Logger` |

## 1. Filter model

`LogModel(icon, tag, level, date, message)` stays the transport type (it is
already what the ViewModels expose), but the filter works on `LogLevel` so it
can also accept the `logic-core` `LogEntry` when `PanelSink` lands
(see [`docs/suggestions/01-logging-redesign.md`](../../../../../../../../../docs/suggestions/01-logging-redesign.md) §4).

```java
package com.eup.codeopsstudio.logger.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.eup.codeopsstudio.logger.LogLevel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One chip in the log filter bar: a predicate over levels plus a count. */
public enum LogLevelFilter {
  ALL(null),
  ERROR(LogLevel.ERROR),
  WARNING(LogLevel.WARN),
  INFO(LogLevel.INFO),
  DEBUG(LogLevel.DEBUG);

  @Nullable private final LogLevel only;

  LogLevelFilter(@Nullable LogLevel only) {
    this.only = only;
  }

  public boolean accepts(@Nullable LogLevel level) {
    if (only == null) return true;
    if (level == null) return false;
    // VERBOSE falls through to DEBUG so nothing is unreachable.
    return level == only
        || (only == LogLevel.DEBUG && level == LogLevel.VERBOSE)
        || (only == LogLevel.WARN && level == LogLevel.WARNING);
  }

  /** Count of {@code levels} accepted by this filter; O(n), n = list size. */
  public int count(@NonNull List<LogLevel> levels) {
    int n = 0;
    for (LogLevel l : levels) if (accepts(l)) n++;
    return n;
  }

  /** Indices (into {@code levels}) accepted by this filter, order preserved. */
  @NonNull
  public List<Integer> indices(@NonNull List<LogLevel> levels) {
    if (levels.isEmpty()) return Collections.emptyList();
    List<Integer> out = new ArrayList<>();
    for (int i = 0; i < levels.size(); i++) if (accepts(levels.get(i))) out.add(i);
    return out;
  }
}
```

`LogLevel` currently spells the warning constant `WARN` but its `label()` is
`"WARNING"`; keep that asymmetry in the enum above (as shown) or fix the
constant once and drop the alias — do not do both.

## 2. Filter bar

`view_log_filter_chips.xml` — five checkable chips in a single-line group.
`selectionRequired="true"` so the list can never be "filtered to nothing by
accident"; `ALL` is checked by default.

```xml
<HorizontalScrollView
    android:id="@+id/log_filter_scroll"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:clipToPadding="false"
    android:paddingHorizontal="12dp"
    android:paddingTop="8dp"
    android:paddingBottom="4dp"
    android:scrollbars="none">

    <com.google.android.material.chip.ChipGroup
        android:id="@+id/log_filter_group"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:chipSpacingHorizontal="6dp"
        app:selectionRequired="true"
        app:singleLine="true"
        app:singleSelection="true">

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_log_all"
            style="@style/Widget.Material3.Chip.Filter"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:checked="true"
            android:text="All" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_log_error"
            style="@style/Widget.Material3.Chip.Filter"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Error" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_log_warn"
            style="@style/Widget.Material3.Chip.Filter"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Warn" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_log_info"
            style="@style/Widget.Material3.Chip.Filter"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Info" />

        <com.google.android.material.chip.Chip
            android:id="@+id/chip_log_debug"
            style="@style/Widget.Material3.Chip.Filter"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Debug" />
    </com.google.android.material.chip.ChipGroup>
</HorizontalScrollView>
```

Binder (works directly on the two existing `ArrayList<LogModel>`s; no model
change needed, and no re-collection of the whole list on chip taps):

```java
package com.eup.codeopsstudio.logger.ui;

import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.eup.codeopsstudio.R;
import com.eup.codeopsstudio.logger.LogLevel;
import com.eup.codeopsstudio.logger.model.LogModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Keeps the log filter chips (label + count) in sync with the current list. */
public final class LogFilterBar {

  public interface Listener {
    void onFilterChanged(@NonNull LogLevelFilter filter);
  }

  private final ChipGroup group;
  private final Chip all;
  private final Map<LogLevelFilter, Chip> chips = new EnumMap<>(LogLevelFilter.class);
  private final Map<LogLevelFilter, CharSequence> baseLabels = new EnumMap<>(LogLevelFilter.class);
  private LogLevelFilter current = LogLevelFilter.ALL;
  @Nullable private Listener listener;

  public LogFilterBar(@NonNull ChipGroup group) {
    this.group = group;
    this.all = group.findViewById(R.id.chip_log_all);
    put(LogLevelFilter.ALL, R.id.chip_log_all);
    put(LogLevelFilter.ERROR, R.id.chip_log_error);
    put(LogLevelFilter.WARNING, R.id.chip_log_warn);
    put(LogLevelFilter.INFO, R.id.chip_log_info);
    put(LogLevelFilter.DEBUG, R.id.chip_log_debug);
    group.setOnCheckedStateChangeListener(
        (g, ids) -> {
          LogLevelFilter next = fromChipId(ids.isEmpty() ? View.NO_ID : ids.get(0));
          if (next == null || next == current) return;
          current = next;
          if (listener != null) listener.onFilterChanged(current);
        });
  }

  private void put(LogLevelFilter filter, int chipId) {
    Chip chip = group.findViewById(chipId);
    if (chip == null) return;
    chips.put(filter, chip);
    baseLabels.put(filter, chip.getText());
  }

  @Nullable
  private LogLevelFilter fromChipId(int id) {
    for (Map.Entry<LogLevelFilter, Chip> e : chips.entrySet()) {
      if (e.getValue().getId() == id) return e.getKey();
    }
    return null;
  }

  public void setListener(@Nullable Listener listener) {
    this.listener = listener;
  }

  @NonNull
  public LogLevelFilter current() {
    return current;
  }

  /** Recomputes counts and re-labels the chips ("Error 3", "All 412"). */
  public void updateCounts(@Nullable List<LogModel> models) {
    List<LogLevel> levels = new ArrayList<>();
    if (models != null) {
      for (LogModel m : models) levels.add(m == null ? null : m.getLevel());
    }
    for (Map.Entry<LogLevelFilter, Chip> e : chips.entrySet()) {
      CharSequence base = baseLabels.get(e.getKey());
      e.getValue().setText(base + " " + e.getKey().count(levels));
    }
    if (all != null) all.setVisibility(levels.isEmpty() ? View.GONE : View.VISIBLE);
  }

  /** Clears counts back to the bare labels (used by the empty state). */
  public void clearCounts() {
    for (Map.Entry<LogLevelFilter, Chip> e : chips.entrySet()) {
      e.getValue().setText(baseLabels.get(e.getKey()));
    }
  }

  /** Deep-links from the "no logs yet" hint card: show everything. */
  public void reset() {
    if (all != null) all.setChecked(true);
  }
}
```

`LogModel.getLevel()` returns `com.eup.codeopsstudio.logger.LogLevel`
(`Level` alias) — confirm the exact enum name when wiring; if
`LogModel` keeps the level as an `int` icon index, add the accessor first
rather than switching on the icon.

## 3. Row layout

`item_log_entry.xml` — replaces `list_item_log.xml` (which is a bare
`TextView` with id `logMessageView`). Keep the id `logMessageView` on the
message `TextView` so `LogAdapter` keeps compiling while the new adapter lands:

```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:background="?attr/selectableItemBackground"
    android:orientation="horizontal"
    android:paddingHorizontal="12dp"
    android:paddingVertical="6dp">

    <TextView
        android:id="@+id/logLevelPill"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:background="@drawable/log_level_pill"
        android:fontFamily="monospace"
        android:minWidth="34dp"
        android:gravity="center"
        android:paddingHorizontal="4dp"
        android:paddingVertical="1dp"
        android:textColor="?attr/colorOnSurface"
        android:textSize="10sp"
        tools:text="ERR" />

    <LinearLayout
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginStart="8dp"
        android:layout_weight="1"
        android:orientation="vertical">

        <TextView
            android:id="@+id/logMetaView"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:maxLines="1"
            android:textColor="?attr/colorOnSurfaceVariant"
            android:textSize="10sp"
            tools:text="12:04:33.812 · MainFragment" />

        <TextView
            android:id="@+id/logMessageView"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:textColor="?attr/colorOnSurface"
            android:textIsSelectable="true"
            android:textSize="12sp"
            tools:text="Clone finished: Cooda → /storage/emulated/0/Cooda" />

        <TextView
            android:id="@+id/logTraceView"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:paddingTop="4dp"
            android:textColor="?attr/colorOnSurfaceVariant"
            android:textSize="11sp"
            android:visibility="gone"
            tools:text="at com.eup.codeopsstudio.git.task.CloneTask.call(CloneTask.java:88)"
            tools:visibility="visible" />
    </LinearLayout>
</LinearLayout>
```

`@drawable/log_level_pill` is a themed shape; the level is carried by the pill
*outline*, not by a saturated fill, so a wall of errors stays readable:

```xml
<!-- res/drawable/log_level_pill.xml -->
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="?attr/colorSurfaceContainerHighest" />
    <corners android:radius="4dp" />
</shape>
```

Colour selectors replace the `int`s currently hard-coded in `Logger`
(`0xFF0D47A1` info / `0xFFFF7043` warn / `0xFFFF0000` error). Add
`res/color/log_level_text.xml`:

```xml
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:color="@color/log_level_error" android:state_activated="true" />
    <item android:color="?attr/colorOnSurfaceVariant" />
</selector>
```

and set it once in `LogRowBinder` via `TextViewCompat.setTextAppearance` or a
per-row `setTextColor`, keyed off the `LogLevel` — the pill keeps
`?attr/colorOnSurface`, the message keeps `?attr/colorOnSurface`, and only the
pill glyph or a 2 dp leading rule takes the level colour. That is what the
mockup shows and it is the only variant that survives both the light and the
night theme.

## 4. Wiring into `IdeLogsFragment`

`fragment_ide_logs.xml` keeps its three ids (`ide_logs_view_flipper`,
`ide_log_recyclerview`, `clear_ide_logs_fab`) and its empty-state child; the
suggested change is one `<include layout="@layout/view_log_filter_chips" />`
above the `ViewFlipper`, plus the existing empty state text moved into a
`MaterialCardView` hint ("Logs from the editor, build and plugins appear
here"). In `IdeLogsFragment`:

```java
// field
private LogFilterBar filterBar;

// onViewCreated, after the adapter is set
filterBar = new LogFilterBar(binding.logFilterGroup);
filterBar.setListener(
    filter -> {
      // filter in place; do not re-submit a new ArrayList on every tap
      logAdapter.setFilter(filter);
      scrollToLastItem();          // existing private method
    });

// updateLayout(): after submitList, keep the counts honest
private void updateLayout(ArrayList<LogModel> logs) {
  // ...existing flipper toggling...
  filterBar.updateCounts(logs);
}
```

`LogAdapter` keeps a `LogLevelFilter` field and returns the filtered subset
from `getItemCount()`/`onBindViewHolder` by mapping the visible position
through `filter.indices(levels)` (cache the index list in `submitList`, which
is O(n) and only runs when the list actually changes). The FAB
(`clear_ide_logs_fab` → `logger.clear()` + `notifyDataSetChanged()`) must also
call `filterBar.clearCounts()`, otherwise the chips keep the numbers of the
deleted rows.

## 5. Not in scope here

Formatting is owned by `logic-core` (`LogFormatter.formatListenerLine`,
`formatCompact`, `timestamp()`) and the sink design is
[`docs/suggestions/01-logging-redesign.md`](../../../../../../../../../docs/suggestions/01-logging-redesign.md);
`logger/sink/README.md` shows the `PanelSink` that produces the structured
entries this panel will render. This note only moves the *presentation* off
hard-coded colours and a single concatenated string.
