/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * <pre>
 *     original author: Blankj
 *     desc  : utils about exception
 * </pre>
 *
 * Moved from {@code com.eup.codeopsstudio.util.ThrowableUtils} into the pure
 * {@code :modules:logic-core} module (no Android imports). The algorithm is
 * unchanged; {@link StackTraces#fullStackTrace(Throwable)} is the same code
 * exposed under the logging package name, and
 * {@link StackTraces#appFrames(Throwable, int)} provides the short app-only
 * view used when the log panel collapses a trace.
 */
package com.github.ojilon.cooda.logic.logging;

public final class ThrowableUtils {

    private static final String LINE_SEP = System.lineSeparator();

    private ThrowableUtils() {
        throw new UnsupportedOperationException("u can't instantiate me...");
    }

    /** Full stack trace including the cause chain, shared frames removed. */
    public static String getFullStackTrace(Throwable throwable) {
        return StackTraces.fullStackTrace(throwable);
    }

    /** Returns the cause chain as a single line, e.g. {@code IOException: x <- IllegalStateException: y}. */
    public static String getCauseChain(Throwable throwable) {
        return StackTraces.causeChain(throwable);
    }

    /** Line separator used in formatted traces (kept for API compatibility). */
    public static String lineSeparator() {
        return LINE_SEP;
    }
}
