/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Static utility interface for logging application events using the standard Android
 * {@link android.util.Log} framework, backed by the pure-JVM logging core
 * {@code com.github.ojilon.cooda.logic.logging.CoodaLog} (in
 * {@code :modules:logic-core}).
 *
 * <h2>What changed (logging redesign)</h2>
 * <ul>
 *   <li><b>Errors are never dropped.</b> Previously {@code logInternal()} returned early
 *       whenever {@code mode(false)} was active (every release build), so logcat, the
 *       in-app log panel and the log file were all silent. Now WARN and ERROR always
 *       pass the gate; VERBOSE/DEBUG/INFO still require debug mode.</li>
 *   <li><b>Stack traces survive.</b> {@code error(tag, msg, throwable)} and
 *       {@code warning(tag, msg, throwable)} format the full cause chain (common frames
 *       removed) and append it to the listener message. The old code also did this for
 *       listeners, but the app's {@code Logger} UI threw the trace away; see Logger.</li>
 *   <li><b>Origin is recorded.</b> Every listener line now ends with
 *       {@code (at File.java:line)} pointing to the caller outside the logging classes.</li>
 *   <li><b>Thread-safety without locks.</b> Timestamp formatting moved to
 *       {@code java.time.DateTimeFormatter} (immutable) — the old
 *       {@code android.icu.text.SimpleDateFormat} needed a {@code synchronized} block.</li>
 * </ul>
 *
 * <p>Usage: call the static methods directly, e.g. {@code ILog.info("MyTag", "User logged in");}.
 * Register {@link LogListener} instances via {@link #addLogListener(LogListener)} to forward
 * logs to files or UI components.
 *
 * @author Etido Peter
 * @since 1.0.3 beta
 */
package com.github.ojilon.cooda.common;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.ojilon.cooda.logic.logging.CoodaLog;
import com.github.ojilon.cooda.logic.logging.LogEntry;
import com.github.ojilon.cooda.logic.logging.LogFormatter;
import com.github.ojilon.cooda.logic.logging.LogSink;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ILog {

    public static final String TAG = "CodeOps-Studio:Logger";
    private static final List<LogListener> logListeners = new CopyOnWriteArrayList<>();

    /** Pure logging core: gate, origin capture, stack-trace formatting, sinks. */
    private static final CoodaLog CORE = new CoodaLog(com.github.ojilon.cooda.logic.logging.LogGate.release());

    private static final LogFormatter FORMATTER = new LogFormatter(
        Constants.DEBUG_LOGS_DATE_FORMAT, java.util.Locale.ROOT, java.time.ZoneId.systemDefault());

    static {
        // Forward accepted entries to android.util.Log (logcat).
        CORE.setInterceptor(ILog::logcat);
        // Fan out to registered LogListeners (file log, in-app panel bridge).
        CORE.addSink(entriesToListeners());
    }

    private ILog() {
        throw new UnsupportedOperationException(
            "This is a utility class and cannot be instantiated");
    }

    // ------------------------------------------------------------------ listeners

    public static void addLogListener(@NonNull LogListener listener) {
        if (!logListeners.contains(Objects.requireNonNull(listener))) {
            logListeners.add(listener);
        }
    }

    public static void removeLogListener(@NonNull LogListener listener) {
        logListeners.remove(Objects.requireNonNull(listener));
    }

    public static void clearLogListeners() {
        logListeners.clear();
    }

    public static int getLogListenersCount() {
        return logListeners.size();
    }

    // ------------------------------------------------------------------ mode

    /**
     * Switches verbose logging on/off. Even when {@code false} (release build),
     * WARN and ERROR entries are still logged so failures remain visible in logcat
     * and in log files.
     */
    public static void mode(boolean isInDebugMode) {
        CORE.setDebugMode(isInDebugMode);
    }

    /** True when verbose logging is enabled (debug build). */
    public static boolean isDebugMode() {
        return CORE.isDebugMode();
    }

    // ------------------------------------------------------------------ levels

    public static void verbose(@NonNull String tag, @NonNull String msg) {
        verbose(tag, msg, null);
    }

    public static void verbose(@NonNull String tag, @NonNull String msg,
        @Nullable Throwable throwable) {
        CORE.log(LogEntry.Level.VERBOSE, tag, msg, throwable);
    }

    public static void debug(@NonNull String tag, @NonNull String msg) {
        debug(tag, msg, null);
    }

    public static void debug(@NonNull String tag, @NonNull String msg,
        @Nullable Throwable throwable) {
        CORE.log(LogEntry.Level.DEBUG, tag, msg, throwable);
    }

    public static void info(@NonNull String tag, @NonNull String msg) {
        info(tag, msg, null);
    }

    public static void info(@NonNull String tag, @NonNull String msg,
        @Nullable Throwable throwable) {
        CORE.log(LogEntry.Level.INFO, tag, msg, throwable);
    }

    public static void warning(@NonNull String tag, @NonNull String msg) {
        warning(tag, msg, null);
    }

    public static void warning(@NonNull String tag, @NonNull String msg,
        @Nullable Throwable throwable) {
        CORE.log(LogEntry.Level.WARN, tag, msg, throwable);
    }

    public static void error(@NonNull String tag, @NonNull String msg) {
        error(tag, msg, null);
    }

    public static void error(@NonNull String tag, @NonNull String msg,
        @Nullable Throwable throwable) {
        CORE.log(LogEntry.Level.ERROR, tag, msg, throwable);
    }

    // ------------------------------------------------------------------ internals

    /** Mirrors an accepted entry to android.util.Log. */
    private static void logcat(LogEntry entry) {
        String text = entry.origin().isEmpty()
            ? entry.message()
            : entry.message() + " (at " + entry.origin() + ")";
        switch (entry.level()) {
            case VERBOSE -> logcatVerbose(entry.tag(), text, entry.trace());
            case DEBUG -> logcatDebug(entry.tag(), text, entry.trace());
            case INFO -> logcatInfo(entry.tag(), text, entry.trace());
            case WARN -> logcatWarn(entry.tag(), text, entry.trace());
            case ERROR -> logcatError(entry.tag(), text, entry.trace());
        }
    }

    private static void logcatVerbose(String tag, String text, String trace) {
        if (trace.isEmpty()) Log.v(tag, text); else Log.v(tag, text + "\n" + trace);
    }

    private static void logcatDebug(String tag, String text, String trace) {
        if (trace.isEmpty()) Log.d(tag, text); else Log.d(tag, text + "\n" + trace);
    }

    private static void logcatInfo(String tag, String text, String trace) {
        if (trace.isEmpty()) Log.i(tag, text); else Log.i(tag, text + "\n" + trace);
    }

    private static void logcatWarn(String tag, String text, String trace) {
        if (trace.isEmpty()) Log.w(tag, text); else Log.w(tag, text + "\n" + trace);
    }

    private static void logcatError(String tag, String text, String trace) {
        if (trace.isEmpty()) Log.e(tag, text); else Log.e(tag, text + "\n" + trace);
    }

    /** Formats each entry once and passes it to every registered listener. */
    private static LogSink entriesToListeners() {
        return entry -> {
            if (logListeners.isEmpty()) {
                return;
            }
            String line = FORMATTER.formatListenerLine(entry);
            for (LogListener listener : logListeners) {
                try {
                    listener.onLog(line);
                } catch (Exception e) {
                    // A bad listener must not crash the app or stop other listeners.
                    Log.e(TAG, "Failure executing LogListener: " + e.getMessage(), e);
                }
            }
        };
    }

    public interface LogListener {
        /**
         * Called when the ILog generates a log entry.
         *
         * @param formattedMessage The complete log message, including
         *     {@code (at File.java:line)} origin and, for errors, the stack trace.
         */
        void onLog(@NonNull String formattedMessage);
    }
}
