/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Decides whether a log entry should be emitted.
 *
 * <p>The original {@code ILog} dropped *everything* (including errors) when the
 * app was not in debug mode: {@code if (!isInDebugMode) return;}. In a release
 * build that meant no console log, no stack trace in logcat and no file log at
 * all. This gate keeps debug builds verbose but always lets severe records
 * through:
 *
 * <ul>
 *   <li>{@code verbose/debug/info}: only in debug mode;</li>
 *   <li>{@code warn/error}: always.</li>
 * </ul>
 */
package com.github.ojilon.cooda.logic.logging;

public final class LogGate {

    private final boolean verboseEnabled;

    public LogGate(boolean verboseEnabled) {
        this.verboseEnabled = verboseEnabled;
    }

    public static LogGate debug() {
        return new LogGate(true);
    }

    public static LogGate release() {
        return new LogGate(false);
    }

    public boolean verboseEnabled() {
        return verboseEnabled;
    }

    /** Returns true when an entry of the given level should be logged. */
    public boolean allows(LogEntry.Level level) {
        if (verboseEnabled) {
            return true;
        }
        return level != null && level.isImportant();
    }
}
