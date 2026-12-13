/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Archive operation facade.
 *
 * <p>The {@link Archive} interface and its {@code OnArchiveListener} callback
 * pattern are candidates for Odin porting. The actual ZIP extraction logic
 * (with its ExecutorService, pause/cancel, two-pass streaming) is stateful
 * and Android-adjacent, so it stays in Java for now.
 *
 * <p>Package: com.github.ojilon.cooda.nativebridge
 */

package com.github.ojilon.cooda.nativebridge;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.ojilon.cooda.common.archive.Archive;

/**
 * Facade for archive operations.
 *
 * <p>Currently delegates to {@code ZIPArchive} in
 * {@code com.github.ojilon.cooda.common.archive}. When Odin is ready,
 * archive extraction can be implemented in Odin and called via JNI,
 * with results written to files and paths returned to Java.
 */
public final class ArchiveFacade {

    private ArchiveFacade() {
        // utility class – no instances
    }

    /**
     * Creates a ZIP archive extraction from a file.
     *
     * @param zipFile    the ZIP file
     * @param destDir    destination directory
     * @param bufferSize I/O buffer size in bytes
     * @return a configured {@link Archive} instance (call {@link Archive#getType()} to verify)
     * @deprecated Use {@link #fromFile(File, File, int, Archive.OnArchiveListener)} instead
     */
    @Deprecated
    @NonNull
    public static Archive fromFile(@NonNull java.io.File zipFile, @NonNull java.io.File destDir, int bufferSize) {
        return com.github.ojilon.cooda.common.archive.ZIPArchive.fromFile(zipFile, destDir, bufferSize);
    }

    /**
     * Creates a ZIP archive extraction from a file with a listener.
     *
     * @param zipFile   the ZIP file
     * @param destDir   destination directory
     * @param bufferSize I/O buffer size in bytes
     * @param listener  progress listener
     * @return a configured {@link Archive} instance
     */
    @NonNull
    public static Archive fromFile(
        @NonNull java.io.File zipFile,
        @NonNull java.io.File destDir,
        int bufferSize,
        @NonNull Archive.OnArchiveListener listener) {
        return com.github.ojilon.cooda.common.archive.ZIPArchive.fromFile(
            zipFile, destDir, bufferSize, listener);
    }

    /**
     * Creates a ZIP archive extraction from an input stream.
     *
     * @param inputStream the input stream
     * @param destDir     destination directory
     * @param bufferSize  I/O buffer size in bytes
     * @param listener    progress listener
     * @return a configured {@link Archive} instance
     */
    @NonNull
    public static Archive fromInputStream(
        @NonNull java.io.InputStream inputStream,
        @NonNull java.io.File destDir,
        int bufferSize,
        @NonNull Archive.OnArchiveListener listener) {
        return com.github.ojilon.cooda.common.archive.ZIPArchive.fromInputStream(
            inputStream, destDir, bufferSize, listener);
    }

    /**
     * Returns the archive type string (e.g. "Compressed::ZIPArchive").
     * Delegates to Odin JNI when available.
     *
     * @param archive the archive instance
     * @return the type string
     */
    @NonNull
    public static String getType(@NonNull Archive archive) {
        if (NativeBackend.isAvailable()) {
            return NativeBackend.nativeArchiveGetType();
        }
        return archive.getType();
    }

    /**
     * A no-op archive listener for cases where progress callbacks are not needed.
     *
     * @return a shared no-op listener
     */
    @NonNull
    public static Archive.OnArchiveListener noOpListener() {
        return new com.github.ojilon.cooda.common.archive.Archive.NoOPListener();
    }
}
