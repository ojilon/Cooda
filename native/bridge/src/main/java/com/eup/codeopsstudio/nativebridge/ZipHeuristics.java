/*
 * Pure-Java ZIP heuristics.
 * No Android framework types, no JNI – easy to unit-test and later move or share.
 *
 * Written in a functional style where it stays readable.
 */

package com.eup.codeopsstudio.nativebridge;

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

    private ZipHeuristics() {}

    /**
     * Returns true when the mime type or file name strongly suggests a ZIP archive.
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
