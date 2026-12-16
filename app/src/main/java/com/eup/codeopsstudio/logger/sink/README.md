# `logger/sink/` — UI log sinks (suggested new package)

**Status: proposed — not created in code yet.** This directory exists only to
hold this note so the suggested paths are obvious.

The plan (see [`docs/suggestions/01-logging-redesign.md`](../../../../../../../../../docs/suggestions/01-logging-redesign.md) §4):

- `PanelSink.java` — a `com.github.ojilon.cooda.logic.logging.LogSink` that
  formats structured `LogEntry` values for the IDE log panel and filters
  `DEBUG`/`INFO`/`VERBOSE` in release builds. It replaces the raw string
  `ILog.LogListener` currently registered in `MainFragment`.

Suggested file (paste when ready):

```java
package com.eup.codeopsstudio.logger.sink;

import androidx.annotation.NonNull;
import com.github.ojilon.cooda.logic.logging.LogEntry;
import com.github.ojilon.cooda.logic.logging.LogEntry.Level;
import com.github.ojilon.cooda.logic.logging.LogFormatter;
import com.github.ojilon.cooda.logic.logging.LogSink;
import java.util.function.Consumer;

public final class PanelSink implements LogSink {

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

Before this can be registered, `ILog` (in `:common`) needs the two thin
forwarding overloads shown in the same doc (`addSink(LogSink)` /
`removeSink(LogSink)` delegating to the private `CoodaLog` instance).
