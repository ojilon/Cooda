/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Pure file-operation facade.
 *
 * <p>Design: all methods are static and side-effect-free where possible,
 * mapping cleanly to Odin procedures. When the Odin core is ready,
 * these methods delegate to JNI instead of Java.
 *
 * <p>Package: com.github.ojilon.cooda.nativebridge
 */

package com.github.ojilon.cooda.nativebridge;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * Facade for pure file operations that are candidates for Odin porting.
 *
 * <p>All methods here are side-effect-free (or near enough) and take/return
 * only primitive types, {@link String}, {@link File}, or {@link List}.
 * No Android {@code Context} or {@code View} types appear.
 *
 * <p>Migration path:
 * <ol>
 *   <li>Java implementation lives in {@code com.github.ojilon.cooda.common.util.FileUtil}</li>
 *   <li>This facade currently delegates to JNI (Odin core) when available,
 *       falling back to Java</li>
 *   <li>When Odin is fully shipping, Java fallbacks are removed</li>
 * </ol>
 */
public final class FileFacade {

    private FileFacade() {
        // utility class – no instances
    }

    /**
     * Returns the file extension (without the leading dot), or {@code ""} if none.
     *
     * @param filePath the file path
     * @return the extension, never {@code null}
     */
    @NonNull
    public static String getFileExtension(@NonNull String filePath) {
        if (NativeBackend.isAvailable()) {
            return NativeBackend.nativeGetFileExtension(filePath);
        }
        return com.github.ojilon.cooda.common.util.FileUtil.getFileExtension(filePath);
    }

    /**
     * Returns the file name without its extension.
     *
     * @param filePath the file path
     * @return the name without extension, never {@code null}
     */
    @NonNull
    public static String getFileNameWithoutExtension(@NonNull String filePath) {
        if (NativeBackend.isAvailable()) {
            return NativeBackend.nativeGetFileNameWithoutExtension(filePath);
        }
        return com.github.ojilon.cooda.common.util.FileUtil.getFileNameWithoutExtension(filePath);
    }

    /**
     * Finds a free file name by appending {@code (1)}, {@code (2)}, etc. if the file exists.
     *
     * @param filename the desired file name
     * @return a free file name, or {@code null} if {@code filename} is {@code null}
     */
    @Nullable
    public static String findFreeFileName(@Nullable String filename) {
        if (filename == null) {
            return null;
        }
        if (NativeBackend.isAvailable()) {
            // JNI does not have file-system access yet; Java fallback handles existence checks
        }
        return com.github.ojilon.cooda.common.util.FileUtil.findFreeFileName(filename);
    }

    /**
     * Returns {@code true} when the string is {@code null} or whitespace-only.
     *
     * @param s the string to check
     * @return {@code true} if null or whitespace
     */
    public static boolean isSpace(@Nullable String s) {
        if (NativeBackend.isAvailable()) {
            return NativeBackend.nativeIsSpace(s);
        }
        return s == null || s.isBlank();
    }

    /**
     * Checks whether a directory contains any files or subdirectories.
     *
     * @param dir the directory
     * @return {@code true} if non-empty
     */
    public static boolean containsFiles(@NonNull File dir) {
        return com.github.ojilon.cooda.common.util.FileUtil.containsFiles(dir);
    }

    /**
     * Creates a directory if it doesn't exist.
     *
     * @param dir the directory
     * @return {@code true} if it exists or was created
     */
    public static boolean createOrExistsDir(@NonNull File dir) {
        return com.github.ojilon.cooda.common.util.FileUtil.createOrExistsDir(dir);
    }

    /**
     * Creates a file (and parent directories) if it doesn't exist.
     *
     * @param file the file
     * @return {@code true} if it exists or was created
     */
    public static boolean createOrExistsFile(@NonNull File file) {
        return com.github.ojilon.cooda.common.util.FileUtil.createOrExistsFile(file);
    }

    /**
     * Renames a file to a new name.
     *
     * @param file    the file to rename
     * @param newName the new name
     * @return {@code true} on success
     */
    public static boolean rename(@NonNull File file, @NonNull String newName) {
        return com.github.ojilon.cooda.common.util.FileUtil.rename(file, newName);
    }

    /**
     * Returns {@code true} when the mime type or file name strongly suggests a ZIP archive.
     *
     * <p>Delegates to {@link ZipHeuristics}. This is a prime candidate for Odin porting
     * since it is pure string logic with no Android types.
     *
     * @param pathOrName file path or name (may be null)
     * @param mimeType   optional mime type (may be null)
     * @return {@code true} if it looks like a ZIP
     */
    public static boolean looksLikeZip(@Nullable String pathOrName, @Nullable String mimeType) {
        return ZipHeuristics.isZipCandidate(
            pathOrName != null ? pathOrName : "",
            mimeType != null ? mimeType : ""
        );
    }

    /**
     * Lists file names in the app's private files directory.
     *
     * <p>Android-dependent: uses {@code Context}. Not an Odin candidate yet.
     *
     * @return array of file names
     */
    @NonNull
    public static String[] listAllFileNamesInFileDir() {
        return com.github.ojilon.cooda.common.util.FileUtil.listAllFileNamesInFileDir();
    }
}
