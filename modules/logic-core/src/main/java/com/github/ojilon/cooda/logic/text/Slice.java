/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Small, allocation-free-friendly helpers on char sequences, in the spirit of
 * Odin's string slicing (strings are just (data, len) and `s[a:b]` is free).
 *
 * <p>Nothing here mutates its input and every method returns a new value or a
 * substring; all are null-safe.
 */
package com.github.ojilon.cooda.logic.text;

public final class Slice {

    private Slice() {
    }

    /** Safe substring: clamps the range instead of throwing IndexOutOfBounds. */
    public static String between(String s, int start, int end) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        int a = Math.max(0, Math.min(start, s.length()));
        int b = Math.max(a, Math.min(end, s.length()));
        return s.substring(a, b);
    }

    /** Substring from {@code start} to the end, clamped. */
    public static String from(String s, int start) {
        if (s == null) {
            return "";
        }
        return between(s, start, s.length());
    }

    /** Everything before the first occurrence of {@code sep}, or the whole string. */
    public static String beforeFirst(String s, String sep) {
        if (s == null) {
            return "";
        }
        int i = sep == null ? -1 : s.indexOf(sep);
        return i < 0 ? s : s.substring(0, i);
    }

    /** Everything after the first occurrence of {@code sep}, or "" when absent. */
    public static String afterFirst(String s, String sep) {
        if (s == null) {
            return "";
        }
        int i = sep == null ? -1 : s.indexOf(sep);
        return i < 0 ? "" : s.substring(i + sep.length());
    }

    /** Everything before the last occurrence of {@code sep}, or the whole string. */
    public static String beforeLast(String s, String sep) {
        if (s == null) {
            return "";
        }
        int i = sep == null ? -1 : s.lastIndexOf(sep);
        return i < 0 ? s : s.substring(0, i);
    }

    /** Everything after the last occurrence of {@code sep}, or "" when absent. */
    public static String afterLast(String s, String sep) {
        if (s == null) {
            return "";
        }
        int i = sep == null ? -1 : s.lastIndexOf(sep);
        return i < 0 ? "" : s.substring(i + sep.length());
    }

    /** Collapses runs of whitespace to a single space and trims. */
    public static String collapseWhitespace(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        boolean previousWasSpace = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!previousWasSpace) {
                    sb.append(' ');
                    previousWasSpace = true;
                }
            } else {
                sb.append(c);
                previousWasSpace = false;
            }
        }
        if (sb.length() > 0 && sb.charAt(sb.length() - 1) == ' ') {
            sb.setLength(sb.length() - 1);
        }
        return sb.toString();
    }

    /**
     * Truncates to at most {@code max} characters, appending an ellipsis when
     * shortened (used for log lines and tool output).
     */
    public static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        if (max <= 0) {
            return "";
        }
        if (s.length() <= max) {
            return s;
        }
        return s.substring(0, Math.max(0, max - 1)) + "…";
    }
}
