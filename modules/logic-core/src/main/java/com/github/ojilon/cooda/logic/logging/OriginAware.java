/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Helper used by log facades to attach "where did this log come from?" to an
 * entry without duplicating stack walking code.
 */
package com.github.ojilon.cooda.logic.logging;

public final class OriginAware {

    private OriginAware() {
    }

    /**
     * Builds a complete {@link LogEntry}: message, severity, tag, origin
     * (first caller frame outside the logging packages) and, when a throwable
     * is given, its full stack trace.
     */
    public static LogEntry entry(LogEntry.Level level, String tag, String message, Throwable error) {
        String trace = error == null ? "" : StackTraces.fullStackTrace(error);
        String text = message == null ? "" : message;
        if (error != null && text.isEmpty()) {
            text = String.valueOf(error);
        }
        return new LogEntry(
            System.currentTimeMillis(),
            level,
            tag,
            text,
            StackTraces.callerOrigin(),
            trace);
    }
}
