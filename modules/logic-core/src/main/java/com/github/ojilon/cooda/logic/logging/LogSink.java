/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Destination for structured log entries (file, console, ring buffer, test spy…).
 *
 * <p>It is a functional interface, so a sink can be a lambda:
 * {@code LogSink file = entry -> writer.write(formatter.formatListenerLine(entry));}
 */
package com.github.ojilon.cooda.logic.logging;

@FunctionalInterface
public interface LogSink {

    /** Called for every entry the logger accepted. Implementations must not throw. */
    void write(LogEntry entry);
}
