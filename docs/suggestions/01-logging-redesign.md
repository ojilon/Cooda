# 01 — Logging redesign: remaining UI/module work

**Already landed on this branch** (see `docs/LOGIC_CORE.md`):

- `com.github.ojilon.cooda.logic.logging.*` in `:modules:logic-core`:
  `LogEntry` (record with `Level`), `LogGate` (WARN/ERROR always pass),
  `LogFormatter`, `LogSink`, `OriginAware`, `CoodaLog`, `StackTraces`,
  `ThrowableUtils`.
- `common/.../ILog.java` is a thin facade over `CoodaLog`: logcat interceptor
  + listener sink, caller origin appended, listeners isolated from failures.
- `common/.../FileLogListener.java` keeps its queue + single writer thread,
  falls back to `<externalFilesDir>/logs` when the public folder is missing.
- `app/.../logger/Logger.java` now keeps stack traces in the IDE panel
  (`formatError`), appends `(at File.java:line)` (`withOrigin`), and timestamps
  via `DateFormats` (thread-safe).
- `app/.../util/ThrowableUtils.java` was removed (identical to the logic-core
  class in the same package name — repoint any import to
  `com.github.ojilon.cooda.logic.logging.ThrowableUtils`).

The suggestions below cover the **UI/plugins side**, which is untouched.

---

## 1. `LogLevel` — delegate to `LogEntry.Level`

`app/src/main/java/com/eup/codeopsstudio/logger/LogLevel.java` duplicates the
level table (`WARN("WARNING")`, …) already present in
`LogEntry.Level` (`label()`). Two tables will drift. Replace the file with a
thin adapter so existing callers (`Logger`, `LogAdapter`, settings screens)
compile unchanged:

```java
package com.eup.codeopsstudio.logger;

import androidx.annotation.Nullable;

import com.github.ojilon.cooda.logic.logging.LogEntry;

/**
 * App-facing log levels. The canonical table lives in
 * {@link LogEntry.Level} (logic-core) so logcat, the log file, the IDE panel
 * and the Odin logger all print the same labels.
 */
public enum LogLevel {

  WARN(LogEntry.Level.WARN),
  INFO(LogEntry.Level.INFO),
  DEBUG(LogEntry.Level.DEBUG),
  ERROR(LogEntry.Level.ERROR);

  private final LogEntry.Level core;

  LogLevel(LogEntry.Level core) {
    this.core = core;
  }

  /** Display label, e.g. "WARNING" for WARN. */
  public String getLevel() {
    return core.label();
  }

  public LogEntry.Level toCore() {
    return core;
  }

  /** Null-safe display label lookup. */
  @Nullable
  public static String getLevel(@Nullable LogLevel level) {
    return level == null ? null : level.getLevel();
  }

  /** Lookup by display label ("DEBUG", "WARNING"…), or {@code null}. */
  @Nullable
  public static LogLevel valueOfLevel(@Nullable String label) {
    if (label == null) {
      return null;
    }
    for (LogLevel logLevel : values()) {
      if (logLevel.getLevel().equalsIgnoreCase(label)) {
        return logLevel;
      }
    }
    return null;
  }

  public static LogLevel fromCore(@Nullable LogEntry.Level core) {
    if (core == null) {
      return INFO;
    }
    for (LogLevel logLevel : values()) {
      if (logLevel.core == core) {
        return logLevel;
      }
    }
    return INFO;
  }
}
```

> Note: `valueOfLevel` becomes case-insensitive and also accepts `"WARN"`
> (the enum name) through a fallback if you extend the loop with
> `logLevel.name().equalsIgnoreCase(label)`.

---

## 2. `LogModel` — build it from a `LogEntry`

Current `Logger` constructs `LogModel` from four separate `CharSequence`s and
`LogModel.equals` compares only the message/tag/date/level (not the UUID).
Adding a factory from a `LogEntry` lets the UI panel and the file listener
show **the same structured data** without re-parsing strings.

Proposed addition in
`app/src/main/java/com/eup/codeopsstudio/logger/model/LogModel.java`
(keep the existing constructors):

```java
import com.github.ojilon.cooda.logic.logging.LogEntry;

/**
 * Builds a UI model from a structured log entry. The date is rendered with
 * the caller's formatter and the message already contains origin + trace.
 */
public static LogModel from(
    @NonNull LogEntry entry,
    @NonNull com.github.ojilon.cooda.logic.logging.LogFormatter formatter) {
  String message = entry.message();
  if (!entry.origin().isEmpty()) {
    message = message + " (at " + entry.origin() + ")";
  }
  if (entry.hasTrace()) {
    message = message + "\n" + entry.trace();
  }
  return new LogModel(
      formatter.timestamp(entry),
      entry.tag(),
      entry.level().label(),
      message);
}
```

Then in `Logger` the per-level methods collapse to:

```java
public void e(String tag, String message, Throwable throwable) {
  if (!isAttached) return;
  if (throwable == null) {
    ILog.error(tag, message);
  } else {
    ILog.error(tag, message, throwable);
  }
  String text = formatError(message, throwable);
  add(new LogModel(formatDate(), tag,
      highlightSpan(getLogLevel(LogLevel.ERROR), 0xffff0000), text));
}
```

> The origin string is captured in `formatError` via `StackTraces.callerOrigin()`;
> because `Logger` is in `com.eup.codeopsstudio.logger` and `StackTraces`
> skips that prefix plus `ILog`, the reported frame is the real caller.

---

## 3. `Logger.add()` mutates the LiveData list in place

`ArrayList<LogModel> currentList = model.getIDELogs().getValue(); currentList.add(log);
model.getIDELogs().postValue(currentList);`

`AsyncListDiffer` compares the **same list instance** with itself on the next
`submitList`, so changed rows may not re-diff reliably, and mutation from a
background thread can race with `DiffUtil` on the main thread. Suggest
copy-on-write:

```java
private void add(@NonNull LogModel log) {
  androidx.lifecycle.MutableLiveData<ArrayList<LogModel>> liveData =
      logClass == LogClass.BUILD ? model.getBUILDLogs() : model.getIDELogs();
  ArrayList<LogModel> current = liveData.getValue();
  ArrayList<LogModel> next = current == null
      ? new ArrayList<>()
      : new ArrayList<>(current);
  next.add(log);
  // LiveData.postValue delivers on main; the adapter keeps its old list intact
  // while DiffUtil runs, because `next` is a fresh instance.
  liveData.postValue(next);
}
```

(If you call `Logger` only from the main thread — `MainFragment` already wraps
`postLog` in `runOnUiThread` — `setValue(next)` is slightly cheaper.)

---

## 4. `MainFragment` listener floods the IDE panel with everything

`MainFragment` registers `ILog.addLogListener(logListener)` in `onResume()`
and forwards every accepted line into the panel. Since WARN/ERROR now pass
the gate in release builds too, release users will see error lines (intended),
but debug builds will stream *every* `ILog.info/debug` call into the same
list, mixing panel entries and `Logger` entries.

Suggested filter: keep the panel's own `Logger` entries, and only mirror
`ILog` lines that are warnings/errors (or all lines when a developer setting
is on). Minimal change in `MainFragment`:

```java
logListener = line -> {
  // File lines start with "[timestamp] [LEVEL/Tag] ...".
  boolean severe = line.contains("[WARNING/") || line.contains("[ERROR/");
  if (!severe && !IdeApplication.isAppInDebugMode()) {
    return; // release: panel shows WARN/ERROR only
  }
  activity.runOnUiThread(() -> logger.postLog(line));
};
```

A cleaner version (suggested next step, needs a new directory — created as a
stub at `app/src/main/java/com/eup/codeopsstudio/logger/sink/README.md`):
register a `LogSink` instead of a string listener via a small bridge:

```java
package com.eup.codeopsstudio.logger.sink;

import androidx.annotation.NonNull;
import com.github.ojilon.cooda.logic.logging.LogEntry;
import com.github.ojilon.cooda.logic.logging.LogEntry.Level;
import com.github.ojilon.cooda.logic.logging.LogFormatter;
import java.util.function.Consumer;

/**
 * Adapts structured LogEntries into UI lines for the IDE log panel.
 * Filtering happens before formatting, so suppressed entries cost nothing.
 */
public final class PanelSink implements com.github.ojilon.cooda.logic.logging.LogSink {

  private final LogFormatter formatter;
  private final Consumer<String> sink;
  private final boolean debugMode;

  public PanelSink(@NonNull LogFormatter formatter,
                   @NonNull Consumer<String> sink,
                   boolean debugMode) {
    this.formatter = formatter;
    this.sink = sink;
    this.debugMode = debugMode;
  }

  @Override
  public void write(@NonNull LogEntry entry) {
    if (!debugMode && entry.level() != Level.WARN && entry.level() != Level.ERROR) {
      return;
    }
    sink.accept(formatter.formatListenerLine(entry));
  }
}
```

To use it, add a `LogSink` forwarding path in `ILog`:

```java
// common/src/main/java/com/github/ojilon/cooda/common/ILog.java
public static void addSink(com.github.ojilon.cooda.logic.logging.LogSink sink) {
  CORE.addSink(sink);
}

public static void removeSink(com.github.ojilon.cooda.logic.logging.LogSink sink) {
  CORE.removeSink(sink);
}
```

Then `MainFragment` keeps a `PanelSink` field and adds/removes it in
`onResume`/`onPause`, replacing the string listener (keep `LogListener` for
backward compatibility until all callers are migrated).

---

## 5. Crash path (`IdeApplication` + `CrashActivity`)

Small fixes in untouched code:

1. **`CrashActivity` crashes if the extra is missing** — `getIntent()
   .getStringExtra("error")` can be `null` (e.g. after process death and
   activity recreation). Guard it:

```java
String error = getString(R.string.msg_app_crashed) + Constants.NEXT_LINE.repeat(2)
    + getString(R.string.msg_crash_report) + ":" + Constants.NEXT_LINE
    + getString(R.string.app_version) + ":" + Wizard.getAppVersionName(this)
    + Constants.NEXT_LINE + getString(R.string.stacktrace) + ":" + Constants.NEXT_LINE
    + java.util.Objects.toString(getIntent().getStringExtra("error"), "(no stack trace)")
    + Constants.NEXT_LINE.repeat(4);
```

2. **Double spacing is accidental** — `Constants.NEXT_LINE.repeat(2)` after
   `msg_app_crashed` plus the `":" + NEXT_LINE` between fields is fine, but
   the `repeat(4)` tail adds empty lines to a selectable view; drop it to
   `NEXT_LINE.repeat(2)` or move to padding.

3. **Uncaught handler** in `IdeApplication.uncaughtException` appends
   `ThrowableUtils.getFullStackTrace(throwable)`. Now that `ThrowableUtils`
   lives in `logic-core` it is already imported; add the cause chain summary
   on top for readability:

```java
errorMessage.append(StackTraces.causeChain(throwable)).append(Constants.NEXT_LINE);
errorMessage.append(ThrowableUtils.getFullStackTrace(throwable));
```

4. **`FileLogListener` is stopped only in `onTerminate()`**, which Android
   documents as "not guaranteed". `uncaughtException` never flushes the writer
   before `Process.killProcess`. Call `fileLogListener.stop()` in
   `uncaughtException` **before** `scheduleProcessTermination()` (the queue is
   drained by the writer thread; `Thread.sleep(SLEEP_DURATION)` already gives
   it time). Optionally expose `flush()` on `CoodaLog`/`FileLogListener`.

---

## 6. Plugin-process modules (`:modules:plugin-api:*`, `plugins:xml-lsp`)

These modules do **not** depend on `:common`, so they still call
`android.util.Log` directly (`IntellisenseService`, `IntellisenseServiceConnection`,
`IntellisenseServiceHandler`, `ServerApplication`, `XMLIntellisenseProvider`,
`plugins/xml-lsp/.../logging/FileLogListener`, `LogInterceptor`).

Two options (pick one per module):

**A. Keep them standalone** — if they may run in a separate process without
the app's `:common` library, keep `android.util.Log` but route through the
logic-core `CoodaLog` so the format matches. Add to the module's
`build.gradle`:

```groovy
implementation project(path: ":modules:logic-core")
```

and in the service:

```java
private static final com.github.ojilon.cooda.logic.logging.CoodaLog LOG =
    com.github.ojilon.cooda.logic.logging.CoodaLog.debug();

static {
  LOG.setInterceptor(entry -> {
    String text = entry.message() + (entry.origin().isEmpty()
        ? "" : " (at " + entry.origin() + ")");
    switch (entry.level()) {
      case ERROR -> Log.e(entry.tag(), text, entry.hasTrace()
          ? new Throwable(entry.trace()) : null);
      case WARN -> Log.w(entry.tag(), text);
      case INFO -> Log.i(entry.tag(), text);
      case DEBUG -> Log.d(entry.tag(), text);
      default -> Log.v(entry.tag(), text);
    }
  });
}
// usage: LOG.error(TAG, "Language Server error", t);
```

**B. Depend on `:common`** — `:modules:plugin-api:intellisense` and
`plugins:xml-lsp` add `implementation project(path: ":common")` and simply
use `ILog` (`ILog.error(TAG, "Language Server error", t)`). This gives one
log file and consistent origin strings everywhere. Check whether the plugin
service runs in a different process first (a separate process still loads the
same classpath, so `:common` works — only the `FileLogListener` file would
need a per-process name).

The `plugins/xml-lsp/.../logging/` package (`LogInterceptor`, `LogManager`,
`FileLogListener`, `ILogObserver`) is a **second implementation** of the app's
`FileLogListener` that shells out to `logcat`. It can be deleted once option
A/B is chosen; if kept, at least replace `Log.e(TAG, msg, e)` with the
`CoodaLog` wrapper above so stack traces are formatted consistently.

---

## 7. Optional: ring-buffer sink for crash reports

If you want the crash screen or a "copy logs" button to include the last N
lines even without the file, add a tiny sink to logic-core (suggested file
`modules/logic-core/src/main/java/com/github/ojilon/cooda/logic/logging/RingBufferSink.java`):

```java
package com.github.ojilon.cooda.logic.logging;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Bounded in-memory log sink; oldest entries are dropped first (thread-safe). */
public final class RingBufferSink implements LogSink {

  private final Deque<LogEntry> entries;
  private final int capacity;

  public RingBufferSink(int capacity) {
    if (capacity <= 0) {
      throw new IllegalArgumentException("capacity must be > 0");
    }
    this.capacity = capacity;
    this.entries = new ArrayDeque<>(capacity);
  }

  @Override
  public synchronized void write(LogEntry entry) {
    if (entries.size() == capacity) {
      entries.removeFirst();
    }
    entries.addLast(entry);
  }

  public synchronized List<LogEntry> snapshot() {
    return new ArrayList<>(entries);
  }

  public synchronized void clear() {
    entries.clear();
  }
}
```

Wire it in `IdeApplication`:

```java
logBuffer = new RingBufferSink(500);
ILog.addLogListener(line -> crashBuffer.append(line).append('\n')); // or
// add an addSink(LogSink) overload as in §4 and register logBuffer directly.
```

(If you prefer to keep logic-core untouched, `LogSink` already exists, so this
class can live in `common` as `com.github.ojilon.cooda.common.logging.RingBufferLog`.)

---

## 8. Checklist

- [ ] `LogLevel` delegating to `LogEntry.Level` (compile + `valueOfLevel` tests)
- [ ] `LogModel.from(LogEntry, LogFormatter)` + `Logger` uses it
- [ ] `Logger.add()` copy-on-write
- [ ] `MainFragment` panel filter (severe-only in release)
- [ ] `CrashActivity` null-safe extra, `IdeApplication` flushes file logger on crash
- [ ] Decide plugin-api / xml-lsp logging path (A or B) and drop duplicate
- [ ] Optional `RingBufferSink` + crash report attachment
