/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Thin JNI surface to libcooda_native.so.
 *
 * Design rules (inspired by WayDirect):
 *  - Only small values cross JNI (status codes, short paths, primitives, version strings).
 *  - Large data is written by native code under the app-private directory and
 *    the path is returned. Never pass big strings or byte arrays through JNI.
 *  - Keep this class as thin as possible. Higher-level orchestration lives in Bridge.
 *
 * The native methods declared here are implemented by Odin code under
 * native/odin/ and native/jni/, compiled to a .so and copied into
 * native/jniLibs/. Every public helper falls back to the pure-Java logic in
 * :modules:logic-core when the library is absent, so behaviour is identical
 * with and without the native backend.
 */

package com.github.ojilon.cooda.nativebridge;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Lowest-level entry point to the native library.
 *
 * <p>Callers should prefer {@link Bridge} for most work. Use this class only when
 * you need the raw native functions or a simple availability check.
 */
public final class NativeBackend {

    private static final String LIBRARY_NAME = "cooda_native";
    private static final boolean LOADED;

    static {
        boolean ok = false;
        try {
            System.loadLibrary(LIBRARY_NAME);
            ok = true;
        } catch (UnsatisfiedLinkError ignored) {
            // Expected on hosts that have not packaged the .so (unit tests, some CI).
        }
        LOADED = ok;
    }

    private NativeBackend() {
        // no instances
    }

    /** True when the native shared library was loaded successfully. */
    public static boolean isAvailable() {
        return LOADED;
    }

    /**
     * Smoke-test / diagnostic entry.
     *
     * @return version string from native, or a fallback when the library is missing
     */
    @NonNull
    public static String version() {
        if (!LOADED) {
            return "cooda_native/unavailable";
        }
        return nativeVersion();
    }

    // -------------------------------------------------------------------------
    // JNI declarations – keep the surface small
    // -------------------------------------------------------------------------

    /** Implemented in Odin under native/odin/cooda_core.odin. */
    @NonNull
    private static native String nativeVersion();

    /**
     * Fast heuristic: does this path / mime look like a ZIP?
     * Native implementation preferred; Java fallback exists for tests.
     */
    private static native boolean isZipCandidateNative(@NonNull String pathOrName,
                                                        @NonNull String mimeType);

    // -------------------------------------------------------------------------
    // File operations (delegated to Odin core via JNI)
    // -------------------------------------------------------------------------

    /** File extension without leading dot, e.g. "zip" from "file.zip". */
    @NonNull
    static native String nativeGetFileExtension(@NonNull String path);

    /** File name without extension, e.g. "file" from "file.zip". */
    @NonNull
    static native String nativeGetFileNameWithoutExtension(@NonNull String path);

    /** True when the string is {@code null} or whitespace-only. */
    public static native boolean nativeIsSpace(@Nullable String s);

    // -------------------------------------------------------------------------
    // Archive operations (delegated to Odin core via JNI)
    // -------------------------------------------------------------------------

    /** Archive type string, e.g. "Compressed::ZIPArchive". */
    @NonNull
    static native String nativeArchiveGetType();

    // -------------------------------------------------------------------------
    // Binary classification (mirrors logic-core BinaryClassifier)
    // -------------------------------------------------------------------------

    /**
     * Native binary/text classification of a byte sample.
     * Implemented in native/odin/classifier.odin.
     */
    private static native boolean nativeIsBinary(@NonNull byte[] sample, int bytesRead,
                                                 @NonNull String fileName, boolean strictPolicy);

    // -------------------------------------------------------------------------
    // Version ordering (mirrors logic-core VersionOrder)
    // -------------------------------------------------------------------------

    /** Native semantic version comparison; negative, zero or positive. */
    private static native int nativeVersionCompare(@NonNull String v1, @NonNull String v2);

    // -------------------------------------------------------------------------
    // Text codec (mirrors logic-core TextCodec base64)
    // -------------------------------------------------------------------------

    /** Native Base64 encode (padded, unwrapped). */
    @Nullable
    private static native String nativeBase64Encode(@Nullable byte[] data);

    /** Native Base64 decode; null on invalid input. */
    @Nullable
    private static native byte[] nativeBase64Decode(@Nullable String text);

    // -------------------------------------------------------------------------
    // Public helpers that hide the native / Java dual path
    // -------------------------------------------------------------------------

    /**
     * Whether the given path or mime type looks like a ZIP archive.
     * Uses native code when available, otherwise a pure-Java fallback.
     */
    public static boolean isZipCandidate(@Nullable String pathOrName, @Nullable String mimeType) {
        final String path = pathOrName != null ? pathOrName : "";
        final String mime = mimeType != null ? mimeType : "";

        if (LOADED) {
            return isZipCandidateNative(path, mime);
        }
        return ZipHeuristics.isZipCandidate(path, mime);
    }

    /**
     * Binary/text classification of a file sample. Uses the native classifier
     * when available, otherwise the pure-Java {@code BinaryClassifier}.
     */
    public static boolean isBinary(@NonNull byte[] sample, int bytesRead,
                                   @NonNull String fileName, boolean strictPolicy) {
        if (LOADED) {
            return nativeIsBinary(sample, bytesRead, fileName, strictPolicy);
        }
        return new com.github.ojilon.cooda.logic.binary.BinaryClassifier()
            .isBinary(sample, bytesRead, fileName, strictPolicy);
    }

    /**
     * Semantic version comparison (alpha &lt; beta &lt; rc &lt; pr &lt; stable).
     * Native when available, otherwise {@code VersionOrder}.
     */
    public static int compareVersions(@Nullable String v1, @Nullable String v2) {
        final String a = v1 != null ? v1 : "";
        final String b = v2 != null ? v2 : "";
        if (LOADED) {
            return nativeVersionCompare(a, b);
        }
        return com.github.ojilon.cooda.logic.versioning.VersionOrder.INSTANCE.compare(a, b);
    }

    /** Base64 encode with native code when available. */
    @Nullable
    public static String base64Encode(@Nullable byte[] data) {
        if (data == null) {
            return "";
        }
        if (LOADED) {
            String nativeResult = nativeBase64Encode(data);
            if (nativeResult != null) {
                return nativeResult;
            }
        }
        return com.github.ojilon.cooda.logic.text.TextCodec.base64Encode2String(data);
    }

    /** Base64 decode with native code when available; empty array on invalid input. */
    @NonNull
    public static byte[] base64Decode(@Nullable String text) {
        if (text == null) {
            return new byte[0];
        }
        if (LOADED) {
            byte[] nativeResult = nativeBase64Decode(text);
            if (nativeResult != null) {
                return nativeResult;
            }
        }
        return com.github.ojilon.cooda.logic.text.TextCodec.base64Decode(text);
    }
}
