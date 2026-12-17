/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Higher-level doorway to native work.
 *
 * Pattern taken from WayDirect:
 *  - JNI only carries small results (status + path or short string).
 *  - Large payloads are written by native code into the app-private tree;
 *    this class (or future PathRegistry) hands the caller the resulting path.
 *
 * For now the surface is deliberately small. We will grow it as we move
 * more logic into the Odin / C++ .so under native/.
 *
 * Package note: com.github.ojilon.cooda replaces the legacy com.eup
 * namespace from the original CodeOps Studio fork.
 */

package com.github.ojilon.cooda.nativebridge;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Preferred entry point for the rest of the app when talking to native code.
 *
 * <p>Keep UI and Android-framework code out of this class. It should stay
 * testable and free of Context / View dependencies where possible.
 *
 * <p>Migration note: as Odin functions are implemented under {@code native/},
 * static methods here should delegate to the corresponding JNI native methods
 * declared in {@link NativeBackend}.
 */
public final class Bridge {

    private Bridge() {
        // utility class – no instances
    }

    /** Convenience: is the native backend present? */
    public static boolean isNativeAvailable() {
        return NativeBackend.isAvailable();
    }

    /** Diagnostic version string (native or fallback). */
    @NonNull
    public static String nativeVersion() {
        return NativeBackend.version();
    }

    /**
     * ZIP heuristic that prefers the native implementation.
     *
     * @param pathOrName file path or simple name (may be null)
     * @param mimeType   optional mime type (may be null)
     */
    public static boolean looksLikeZip(@Nullable String pathOrName, @Nullable String mimeType) {
        return NativeBackend.isZipCandidate(pathOrName, mimeType);
    }

    /**
     * Binary/text classification of a file sample.
     * Prefers Odin ({@code native/odin/classifier.odin}); falls back to the pure
     * Java {@code BinaryClassifier} in {@code :modules:logic-core} — same weights
     * and thresholds in both implementations.
     */
    public static boolean isBinary(@NonNull byte[] sample, int bytesRead,
                                   @NonNull String fileName, boolean strictPolicy) {
        return NativeBackend.isBinary(sample, bytesRead, fileName, strictPolicy);
    }

    /** Semantic version comparison (negative / zero / positive). */
    public static int compareVersions(@Nullable String v1, @Nullable String v2) {
        return NativeBackend.compareVersions(v1, v2);
    }

    /** Base64 encode; padded, unwrapped output. */
    public static String base64Encode(@Nullable byte[] data) {
        return NativeBackend.base64Encode(data);
    }

    /** Base64 decode; returns an empty array for invalid input. */
    @NonNull
    public static byte[] base64Decode(@Nullable String text) {
        return NativeBackend.base64Decode(text);
    }

    /*
     * Future methods will follow the pattern:
     *
     *   public static ResultPath runHeavyAction(String actionId, String inputPath) {
     *       // native writes result under cache/cooda/results/...
     *       // returns a small status + absolute path
     *   }
     *
     * The actual ResultPath / PathRegistry types will be added when the first
     * real file-backed native operation lands.
     */
}
