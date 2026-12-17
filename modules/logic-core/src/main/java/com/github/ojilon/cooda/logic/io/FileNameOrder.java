/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure comparators for file/plugin lists. Extracted from
 * {@code common.io.comparator.*} — the same ordering rules without Android.
 *
 * <p>Matching rules copied from the original:
 * <ul>
 *   <li>{@code showDirectoriesFirst} puts directories before files;</li>
 *   <li>case handling follows {@link CaseMode} (SENSITIVE / INSENSITIVE / SYSTEM);</li>
 *   <li>a null name sorts before a non-null name.</li>
 * </ul>
 */
package com.github.ojilon.cooda.logic.io;

import java.util.Comparator;
import java.util.Locale;

public final class FileNameOrder {

    /** Case-sensitivity modes, mirroring commons-io's {@code IOCase}. */
    public enum CaseMode {
        SENSITIVE,
        INSENSITIVE,
        SYSTEM
    }

    /** Minimal view of a file entry; avoids coupling this module to java.io.File. */
    public record Entry(String name, boolean directory) {
    }

    private final boolean directoriesFirst;
    private final CaseMode caseMode;

    public FileNameOrder(boolean directoriesFirst, CaseMode caseMode) {
        this.directoriesFirst = directoriesFirst;
        this.caseMode = caseMode == null ? CaseMode.SENSITIVE : caseMode;
    }

    public static FileNameOrder directoriesFirst(CaseMode mode) {
        return new FileNameOrder(true, mode);
    }

    public Comparator<Entry> comparator() {
        return this::compare;
    }

    public Comparator<String> nameComparator() {
        return this::compareNames;
    }

    public int compare(Entry a, Entry b) {
        if (directoriesFirst && a.directory() != b.directory()) {
            return a.directory() ? -1 : 1;
        }
        return compareNames(a.name(), b.name());
    }

    public int compareNames(String a, String b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        return checkCompareTo(a, b);
    }

    private int checkCompareTo(String a, String b) {
        switch (caseMode) {
            case INSENSITIVE:
                return a.compareToIgnoreCase(b);
            case SYSTEM:
            case SENSITIVE:
            default:
                return a.compareTo(b);
        }
    }

    /** Lower-cased name for display/matching helpers. */
    public static String fold(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
