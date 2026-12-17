/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure formatting of {@link LogEntry} into the lines written to logcat, the
 * in-app log panel and the freeze/debug log file.
 *
 * <p>All formatters are immutable/stateless, so they are thread-safe without
 * locks (the old {@code android.icu.text.SimpleDateFormat} needed a
 * {@code synchronized} block around every call).
 */
package com.github.ojilon.cooda.logic.logging;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class LogFormatter {

    /** Default timestamp format for logcat/file lines (matches DEBUG_LOGS_DATE_FORMAT). */
    public static final String DEFAULT_TIMESTAMP_PATTERN = "yyyy-MM-dd HH:mm:ss.SSS";

    private static final DateTimeFormatter DEFAULT_FORMATTER =
        DateTimeFormatter.ofPattern(DEFAULT_TIMESTAMP_PATTERN, Locale.ROOT).withZone(ZoneId.systemDefault());

    private final DateTimeFormatter timestampFormatter;

    public LogFormatter() {
        this(DEFAULT_FORMATTER);
    }

    public LogFormatter(String pattern, Locale locale, ZoneId zone) {
        this(DateTimeFormatter.ofPattern(pattern, locale == null ? Locale.ROOT : locale)
            .withZone(zone == null ? ZoneId.systemDefault() : zone));
    }

    private LogFormatter(DateTimeFormatter timestampFormatter) {
        this.timestampFormatter = timestampFormatter;
    }

    /**
     * Full format used by {@code ILog.LogListener} implementations (file log,
     * in-app panel):
     *
     * <pre>
     * [2026-12-16 13:04:21.118] [ERROR/CodeEditorPane] File not found (at CodeEditorPane.open(CodeEditorPane.java:412))
     * java.io.FileNotFoundException: ...
     *     at ...
     * </pre>
     */
    public String formatListenerLine(LogEntry entry) {
        StringBuilder sb = new StringBuilder(128);
        sb.append('[').append(timestamp(entry)).append("] [")
            .append(entry.level().label()).append('/').append(entry.tag()).append("] ")
            .append(entry.message());
        if (!entry.origin().isEmpty()) {
            sb.append(" (at ").append(entry.origin()).append(')');
        }
        if (entry.hasTrace()) {
            sb.append('\n').append(entry.trace());
        }
        return sb.toString();
    }

    /**
     * Compact one-line format for logcat-style consoles:
     * {@code E/Tag: message (at Origin)}.
     */
    public String formatCompact(LogEntry entry) {
        char levelChar = switch (entry.level()) {
            case VERBOSE -> 'V';
            case DEBUG -> 'D';
            case INFO -> 'I';
            case WARN -> 'W';
            case ERROR -> 'E';
        };
        StringBuilder sb = new StringBuilder(64);
        sb.append(levelChar).append('/').append(entry.tag()).append(": ").append(entry.message());
        if (!entry.origin().isEmpty()) {
            sb.append(" (at ").append(entry.origin()).append(')');
        }
        return sb.toString();
    }

    /** Timestamp part only (used when the UI renders date and message separately). */
    public String timestamp(LogEntry entry) {
        return timestampFormatter.format(Instant.ofEpochMilli(entry.timestampMillis()));
    }
}
