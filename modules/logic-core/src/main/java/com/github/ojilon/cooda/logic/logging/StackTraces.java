/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure stack-trace formatting, extracted from {@code ThrowableUtils} and
 * extended with a small caller-origin helper for the logger.
 *
 * <p>Works on every JVM/Android level: uses only
 * {@link Throwable#printStackTrace}, {@link StackTraceElement} and strings.
 */
package com.github.ojilon.cooda.logic.logging;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

public final class StackTraces {

    /** Prefixes of classes that belong to the logging machinery itself. */
    private static final String[] INTERNAL_PREFIXES = {
        "com.github.ojilon.cooda.logic.logging.",
        "com.github.ojilon.cooda.common.ILog",
        "com.github.ojilon.cooda.common.logging.",
        "com.eup.codeopsstudio.logger.",
        "java.lang.Thread",
    };

    private static final String LINE_SEP = System.lineSeparator();

    private StackTraces() {
    }

    /**
     * Formats a throwable with its full cause chain, removing frames that are
     * shared between a cause and its wrapper (same algorithm as the original
     * {@code ThrowableUtils.getFullStackTrace}).
     */
    public static String fullStackTrace(Throwable throwable) {
        if (throwable == null) {
            return "";
        }
        final List<Throwable> throwableList = new ArrayList<>();
        Throwable current = throwable;
        while (current != null && !throwableList.contains(current)) {
            throwableList.add(current);
            current = current.getCause();
        }
        final int size = throwableList.size();
        final List<String> frames = new ArrayList<>();
        List<String> nextTrace = frameList(throwableList.get(size - 1));
        for (int i = size; --i >= 0; ) {
            final List<String> trace = nextTrace;
            if (i != 0) {
                nextTrace = frameList(throwableList.get(i - 1));
                removeCommonFrames(trace, nextTrace);
            }
            if (i == size - 1) {
                frames.add(throwableList.get(i).toString());
            } else {
                frames.add(" Caused by: " + throwableList.get(i).toString());
            }
            frames.addAll(trace);
        }
        StringBuilder sb = new StringBuilder();
        for (String element : frames) {
            sb.append(element).append(LINE_SEP);
        }
        return sb.toString();
    }

    private static List<String> frameList(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw, true);
        throwable.printStackTrace(pw);
        String[] lines = sw.toString().split("\\r?\\n|\\r");
        List<String> frames = new ArrayList<>();
        boolean traceStarted = false;
        for (String line : lines) {
            int at = line.indexOf("at ");
            if (at != -1 && line.substring(0, at).trim().isEmpty()) {
                traceStarted = true;
                frames.add(line);
            } else if (traceStarted) {
                break;
            }
        }
        return frames;
    }

    private static void removeCommonFrames(List<String> causeFrames, List<String> wrapperFrames) {
        int causeFrameIndex = causeFrames.size() - 1;
        int wrapperFrameIndex = wrapperFrames.size() - 1;
        while (causeFrameIndex >= 0 && wrapperFrameIndex >= 0) {
            String causeFrame = causeFrames.get(causeFrameIndex);
            String wrapperFrame = wrapperFrames.get(wrapperFrameIndex);
            if (causeFrame.equals(wrapperFrame)) {
                causeFrames.remove(causeFrameIndex);
            }
            causeFrameIndex--;
            wrapperFrameIndex--;
        }
    }

    /** Condensed one-line description of a throwable's cause chain (no frames). */
    public static String causeChain(Throwable t) {
        if (t == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        Throwable current = t;
        int depth = 0;
        while (current != null && depth < 16) {
            if (depth > 0) {
                sb.append(" <- ");
            }
            sb.append(current.getClass().getSimpleName());
            if (current.getMessage() != null) {
                sb.append(": ").append(current.getMessage());
            }
            current = current.getCause();
            depth++;
        }
        return sb.toString();
    }

    /**
     * Captures where a log call came from, skipping the logging classes
     * themselves.
     *
     * @return the first caller frame outside the logging package, e.g.
     *     {@code MainFragment.onViewCreated(MainFragment.java:214)}, or
     *     {@code "unknown source"} when no frame is found.
     */
    public static String callerOrigin() {
        StackTraceElement[] frames = new Throwable().getStackTrace();
        for (StackTraceElement frame : frames) {
            String cls = frame.getClassName();
            if (isInternal(cls)) {
                continue;
            }
            return shortOrigin(frame);
        }
        return "unknown source";
    }

    /**
     * Same as {@link #callerOrigin()} but skips an additional number of
     * non-internal frames (e.g. 1 when {@code Logger} already captured its own
     * caller and wants the caller's caller).
     */
    public static String callerOrigin(int extraSkip) {
        StackTraceElement[] frames = new Throwable().getStackTrace();
        int skipped = 0;
        for (StackTraceElement frame : frames) {
            String cls = frame.getClassName();
            if (isInternal(cls)) {
                continue;
            }
            if (skipped < extraSkip) {
                skipped++;
                continue;
            }
            return shortOrigin(frame);
        }
        return "unknown source";
    }

    /**
     * True when the class belongs to the logging machinery (should be hidden as
     * the reported origin). Test classes are never internal, even when they live
     * in the logging package, so tests exercising the logger see themselves as
     * the caller.
     */
    public static boolean isInternal(String className) {
        if (className == null) {
            return false;
        }
        if (className.endsWith("Test") || className.endsWith("Tests")
            || className.endsWith("TestCase") || className.contains("Test$")) {
            return false;
        }
        for (String prefix : INTERNAL_PREFIXES) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** {@code SimpleClass.method(File.java:42)} — package stripped for readability. */
    public static String shortOrigin(StackTraceElement frame) {
        String cls = frame.getClassName();
        int dot = cls.lastIndexOf('.');
        String simple = dot >= 0 ? cls.substring(dot + 1) : cls;
        String file = frame.getFileName() == null ? "Unknown Source" : frame.getFileName();
        String line = frame.getLineNumber() > 0 ? ":" + frame.getLineNumber() : "";
        return simple + "." + frame.getMethodName() + "(" + file + line + ")";
    }

    /**
     * Picks the frames considered "app code" from a throwable (first N frames
     * whose class is not {@code java.*}/{@code android.*}/{@code androidx.*}).
     * Useful for the UI when the log panel shows a short summary above the full trace.
     */
    public static List<String> appFrames(Throwable t, int max) {
        List<String> result = new ArrayList<>();
        if (t == null) {
            return result;
        }
        for (StackTraceElement frame : t.getStackTrace()) {
            String cls = frame.getClassName();
            if (cls.startsWith("java.") || cls.startsWith("javax.")
                || cls.startsWith("android.") || cls.startsWith("androidx.")
                || cls.startsWith("kotlin.")) {
                continue;
            }
            result.add(shortOrigin(frame));
            if (result.size() >= max) {
                break;
            }
        }
        return result;
    }
}
