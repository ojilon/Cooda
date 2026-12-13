/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Pure-Java ZIP heuristics.
 * No Android framework types, no JNI – easy to unit-test and later move or share.
 *
 * Written in a functional style where it stays readable.
 *
 * Migration note: this class is a candidate for reimplementation in Odin.
 * The static methods here are side-effect-free and map cleanly to Odin
 * procedures, which is why they live in native/bridge rather than in
 * app/ or code-editor/.
 */

package com.github.ojilon.cooda.nativebridge;

import androidx.annotation.NonNull;

import java.util.Locale;
import java.util.Set;

/**
 * Lightweight, side-effect-free helpers for recognising ZIP-like files.
 */
public final class ZipHeuristics {

    private static final String ZIP_MIME = "application/zip";
    private static final Set<String> ZIP_EXTENSIONS = Set.of(
            ".zip", ".jar", ".apk", ".aab", ".xapk", ".apks"
    );

    private ZipHeuristics() {
        // utility class – no instances
    }

    /**
     * Returns true when the mime type or file name strongly suggests a ZIP archive.
     *
     * <p>Implementation note: this is pure logic (no Android types, no JNI).
     * It can be reimplemented verbatim in Odin when the native bridge matures.
     */
    public static boolean isZipCandidate(@NonNull String pathOrName, @NonNull String mimeType) {
        if (!mimeType.isEmpty() && ZIP_MIME.equalsIgnoreCase(mimeType)) {
            return true;
        }
        return hasZipExtension(pathOrName);
    }

    private static boolean hasZipExtension(@NonNull String pathOrName) {
        if (pathOrName.isEmpty()) {
            return false;
        }

        // Take only the final component (works for both / and \ separators)
        final int slash = Math.max(pathOrName.lastIndexOf('/'), pathOrName.lastIndexOf('\\'));
        final String name = (slash >= 0 ? pathOrName.substring(slash + 1) : pathOrName)
                .toLowerCase(Locale.ROOT);

        return ZIP_EXTENSIONS.stream().anyMatch(name::endsWith);
    }
}
