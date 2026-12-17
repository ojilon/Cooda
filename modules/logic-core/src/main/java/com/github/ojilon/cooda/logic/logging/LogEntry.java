/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Immutable log record used by the pure logging core.
 *
 * <p>A {@code LogEntry} carries everything needed to answer "what happened,
 * where exactly, and why": the message, the severity, the tag, the **origin**
 * (the file:line that produced the log, see {@link StackTraces#callerOrigin()})
 * and, for errors, the formatted **stack trace**.
 *
 * <p>It is a Java record: immutable, concise, automatic {@code equals},
 * {@code hashCode} and {@code toString}. It has no Android dependencies, so
 * it can be unit-tested on a desktop JVM and reused by the HTML map tools.
 */
package com.github.ojilon.cooda.logic.logging;

public record LogEntry(
    long timestampMillis,
    Level level,
    String tag,
    String message,
    String origin,
    String trace) {

    /** Severity levels, ordered from noisiest to most severe. */
    public enum Level {
        VERBOSE("VERBOSE"),
        DEBUG("DEBUG"),
        INFO("INFO"),
        WARN("WARNING"),
        ERROR("ERROR");

        private final String label;

        Level(String label) {
            this.label = label;
        }

        /** Display label (matches the app's historical strings, e.g. WARN → WARNING). */
        public String label() {
            return label;
        }

        /** True for levels that are always worth recording, even in release builds. */
        public boolean isImportant() {
            return this == WARN || this == ERROR;
        }
    }

    public LogEntry {
        tag = tag == null ? "" : tag;
        message = message == null ? "" : message;
        origin = origin == null ? "" : origin;
        trace = trace == null ? "" : trace;
        level = level == null ? Level.INFO : level;
    }

    /** Convenience factory without trace/origin. */
    public static LogEntry of(Level level, String tag, String message) {
        return new LogEntry(System.currentTimeMillis(), level, tag, message, "", "");
    }

    /** True when this entry carries a stack trace. */
    public boolean hasTrace() {
        return !trace.isEmpty();
    }
}
