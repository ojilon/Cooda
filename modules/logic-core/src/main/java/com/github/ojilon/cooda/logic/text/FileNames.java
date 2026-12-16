/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure file-name helpers, extracted from {@code FileUtil} and
 * {@code FileManager}. No filesystem access here: "does it exist?" is passed
 * in as a {@link java.util.function.Predicate} so the logic is testable.
 */
package com.github.ojilon.cooda.logic.text;

import java.util.Locale;
import java.util.function.Predicate;

public final class FileNames {

    private FileNames() {
    }

    /** True when {@code s} is null or contains only whitespace (Java 11+ {@code isBlank}). */
    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /**
     * Extension without the leading dot, or {@code ""}.
     *
     * <p>Same rules as {@code FileUtil.getFileExtension(String)}: the separator is
     * either {@code '/'} or {@code '\'} (covers both Android and test paths).
     */
    public static String extensionOf(String path) {
        if (isBlank(path)) {
            return "";
        }
        int lastPoi = path.lastIndexOf('.');
        int lastSep = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        if (lastPoi == -1 || lastSep >= lastPoi) {
            return "";
        }
        return path.substring(lastPoi + 1);
    }

    /** Lower-case extension without dot, or {@code ""}. */
    public static String extensionLower(String path) {
        return extensionOf(path).toLowerCase(Locale.ROOT);
    }

    /** File name without extension (and without directories). */
    public static String nameWithoutExtension(String path) {
        if (isBlank(path)) {
            return "";
        }
        int lastPoi = path.lastIndexOf('.');
        int lastSep = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        if (lastSep == -1) {
            return lastPoi == -1 ? path : path.substring(0, lastPoi);
        }
        if (lastPoi == -1 || lastSep > lastPoi) {
            return path.substring(lastSep + 1);
        }
        return path.substring(lastSep + 1, lastPoi);
    }

    /**
     * Finds a free sibling name by appending {@code " (2)"}, {@code " (3)"}…
     * before the extension (the original code cancelled the first rename, so
     * the second free slot is called {@code "name (2).ext"} — preserved).
     *
     * @param filename the desired path
     * @param exists predicate checking whether a candidate path is taken
     * @return a free path, or {@code null} if {@code filename} is {@code null}
     */
    public static String findFreeName(String filename, Predicate<String> exists) {
        if (filename == null) {
            return null;
        }
        if (!exists.test(filename)) {
            return filename;
        }
        int dot = filename.lastIndexOf('.');
        String name;
        String ext;
        if (dot != -1) {
            name = filename.substring(0, dot);
            ext = filename.substring(dot);
        } else {
            name = filename;
            ext = "";
        }
        int num = 1;
        String candidate;
        do {
            num++;
            candidate = name + " (" + num + ")" + ext;
        } while (exists.test(candidate));
        return candidate;
    }

    /**
     * Reimplementation of {@code FileManager.isValidTextFile(String)}.
     *
     * <p>The original built a regex alternation from
     * {@code BinaryFileChecker.BINARY_FILE_FORMATS} but looped
     * {@code i <= length} and indexed {@code formats[i]} in both branches,
     * throwing {@link ArrayIndexOutOfBoundsException} for every input (the
     * method had no callers). The fixed version checks the extension against
     * the binary-format table directly, which is what the method intended.
     *
     * @param documentName file name or path
     * @return {@code true} when the file is not one of the known binary formats
     */
    public static boolean isValidTextFile(String documentName) {
        String ext = extensionLower(documentName);
        if (ext.isEmpty()) {
            return true;
        }
        for (String binary : com.github.ojilon.cooda.logic.binary.BinaryTables.BINARY_FILE_FORMATS) {
            if (binary.equalsIgnoreCase(ext)) {
                return false;
            }
        }
        return true;
    }
}
