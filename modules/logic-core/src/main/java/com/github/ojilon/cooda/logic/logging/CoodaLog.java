/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure-JVM logging core: gate → origin capture → stack trace → sinks.
 *
 * <p>Android's {@code ILog} (in {@code :common}) is a thin facade over this
 * class: it forwards to {@code android.util.Log} and registers an
 * {@link #addSink(LogSink) addSink} for the listeners (file log, in-app log
 * panel). Everything here is testable on a desktop JVM.
 *
 * <h2>What this fixes compared to the old ILog</h2>
 * <ol>
 *   <li><b>Severe logs survive release builds.</b> The old gate dropped every
 *       log when {@code ILog.mode(false)} was set (release). Now WARN and ERROR
 *       always pass; VERBOSE/DEBUG/INFO only in debug mode.</li>
 *   <li><b>Errors keep their stack trace.</b> The old {@code Logger.e(tag, msg, t)}
 *       formatted only {@code message} for the UI model, so the stack trace
 *       disappeared from the IDE log panel. Every entry now carries
 *       {@code trace} (full cause chain, common frames removed).</li>
 *   <li><b>Every entry records its origin</b> — the first stack frame outside
 *       the logging classes, e.g. {@code CodeEditorPane.open(CodeEditorPane.java:412)}.</li>
 *   <li><b>No global mutable state.</b> The logger is an object; tests can build
 *       their own instance instead of flipping a static flag.</li>
 *   <li><b>No Android types.</b> Timestamps use {@code java.time} (API 26+),
 *       not {@code android.icu.text.SimpleDateFormat}, and the logger is
 *       thread-safe without {@code synchronized} (DateTimeFormatter is immutable).</li>
 * </ol>
 */
package com.github.ojilon.cooda.logic.logging;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class CoodaLog {

    /** Callback receiving each accepted entry (in addition to sinks). */
    @FunctionalInterface
    public interface Listener {
        void onEntry(LogEntry entry);
    }

    private volatile LogGate gate;
    private final List<LogSink> sinks = new CopyOnWriteArrayList<>();
    private volatile Consumer<LogEntry> interceptor;

    public CoodaLog(LogGate gate) {
        this.gate = Objects.requireNonNull(gate, "gate");
    }

    /** Debug-mode logger: everything passes the gate. */
    public static CoodaLog debug() {
        return new CoodaLog(LogGate.debug());
    }

    /** Release-mode logger: only WARN and ERROR pass the gate. */
    public static CoodaLog release() {
        return new CoodaLog(LogGate.release());
    }

    /** Flips debug/release gating at runtime (e.g. {@code ILog.mode(bool)}). */
    public void setDebugMode(boolean debugMode) {
        this.gate = new LogGate(debugMode);
    }

    public boolean isDebugMode() {
        return gate.verboseEnabled();
    }

    public boolean isEnabled(LogEntry.Level level) {
        return gate.allows(level);
    }

    /** Registers a sink (file log, UI panel, console…). Duplicate registration is ignored. */
    public void addSink(LogSink sink) {
        Objects.requireNonNull(sink, "sink");
        if (!sinks.contains(sink)) {
            sinks.add(sink);
        }
    }

    public void removeSink(LogSink sink) {
        sinks.remove(sink);
    }

    public int sinkCount() {
        return sinks.size();
    }

    /**
     * Optional hook invoked for every accepted entry before sinks run (used by
     * the Android facade to forward to {@code android.util.Log}).
     */
    public void setInterceptor(Consumer<LogEntry> interceptor) {
        this.interceptor = interceptor;
    }

    // ------------------------------------------------------------------ API

    public void log(LogEntry.Level level, String tag, String message) {
        log(level, tag, message, null);
    }

    public void log(LogEntry.Level level, String tag, String message, Throwable error) {
        if (!gate.allows(level)) {
            return;
        }
        LogEntry entry = OriginAware.entry(level, tag, message, error);
        emit(entry);
    }

    /** Emits an already-built entry (the gate is still applied). */
    public void emit(LogEntry entry) {
        if (entry == null || !gate.allows(entry.level())) {
            return;
        }
        Consumer<LogEntry> hook = interceptor;
        if (hook != null) {
            try {
                hook.accept(entry);
            } catch (RuntimeException ignored) {
                // an interceptor must never break logging
            }
        }
        for (LogSink sink : sinks) {
            try {
                sink.write(entry);
            } catch (RuntimeException sinkFailure) {
                // One bad sink must not stop the others.
                if (sink != null) {
                    System.err.println("CoodaLog sink failed: " + sinkFailure);
                }
            }
        }
    }

    public void verbose(String tag, String message) {
        log(LogEntry.Level.VERBOSE, tag, message);
    }

    public void verbose(String tag, String message, Throwable error) {
        log(LogEntry.Level.VERBOSE, tag, message, error);
    }

    public void debug(String tag, String message) {
        log(LogEntry.Level.DEBUG, tag, message);
    }

    public void debug(String tag, String message, Throwable error) {
        log(LogEntry.Level.DEBUG, tag, message, error);
    }

    public void info(String tag, String message) {
        log(LogEntry.Level.INFO, tag, message);
    }

    public void info(String tag, String message, Throwable error) {
        log(LogEntry.Level.INFO, tag, message, error);
    }

    public void warn(String tag, String message) {
        log(LogEntry.Level.WARN, tag, message);
    }

    public void warn(String tag, String message, Throwable error) {
        log(LogEntry.Level.WARN, tag, message, error);
    }

    public void error(String tag, String message) {
        log(LogEntry.Level.ERROR, tag, message);
    }

    public void error(String tag, String message, Throwable error) {
        log(LogEntry.Level.ERROR, tag, message, error);
    }
}
