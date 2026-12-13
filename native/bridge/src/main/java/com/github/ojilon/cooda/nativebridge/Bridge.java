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
