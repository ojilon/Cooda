/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Pure encoding/decoding facade.
 *
 * <p>All methods are static, side-effect-free, and take/return only
 * {@link String}, {@link byte[]}, or {@link CharSequence}. No Android types.
 *
 * <p>These map directly to Odin string procedures and are prime candidates
 * for reimplementation in {@code native/odin/}.
 *
 * <p>Package: com.github.ojilon.cooda.nativebridge
 */

package com.github.ojilon.cooda.nativebridge;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Facade for pure encoding/decoding operations.
 *
 * <p>Delegates to {@code com.github.ojilon.cooda.common.util.EncodeUtils}.
 * Encoding remains in Java until its Odin JNI routes are implemented.
 */
public final class EncodingFacade {

    private EncodingFacade() {
        // utility class – no instances
    }

    /**
     * Decodes a Base64-encoded string to bytes.
     *
     * @param input the Base64 string
     * @return decoded bytes, never {@code null}
     */
    @NonNull
    public static byte[] base64Decode(@Nullable String input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.base64Decode(input);
    }

    /**
     * Encodes bytes to a Base64 string.
     *
     * @param input the bytes
     * @return Base64 string, never {@code null}
     */
    @NonNull
    public static String base64Encode2String(@Nullable byte[] input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.base64Encode2String(input);
    }

    /**
     * Encodes bytes to Base64 bytes.
     *
     * @param input the bytes
     * @return Base64 bytes, never {@code null}
     */
    @NonNull
    public static byte[] base64Encode(@Nullable byte[] input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.base64Encode(input);
    }

    /**
     * Decodes a binary-encoded string (space-separated 8-bit binary values) to UTF-8.
     *
     * @param input the binary string
     * @return decoded string, never {@code null}
     */
    @NonNull
    public static String binaryDecode(@Nullable String input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.binaryDecode(input);
    }

    /**
     * Encodes a string to space-separated 8-bit binary values.
     *
     * @param input the string
     * @return binary string, never {@code null}
     */
    @NonNull
    public static String binaryEncode(@Nullable String input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.binaryEncode(input);
    }

    /**
     * Decodes an HTML-encoded string.
     *
     * @param input the HTML-encoded string
     * @return decoded CharSequence, never {@code null}
     */
    @NonNull
    public static CharSequence htmlDecode(@Nullable String input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.htmlDecode(input);
    }

    /**
     * Encodes a string to HTML entities.
     *
     * @param input the string
     * @return HTML-encoded string, never {@code null}
     */
    @NonNull
    public static String htmlEncode(@Nullable CharSequence input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.htmlEncode(input);
    }

    /**
     * Decodes a URL-encoded string.
     *
     * @param input the URL-encoded string
     * @return decoded string, never {@code null}
     */
    @NonNull
    public static String urlDecode(@Nullable String input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.urlDecode(input);
    }

    /**
     * Encodes a string for URL usage.
     *
     * @param input the string
     * @return URL-encoded string, never {@code null}
     */
    @NonNull
    public static String urlEncode(@Nullable String input) {
        return com.github.ojilon.cooda.common.util.EncodeUtils.urlEncode(input);
    }
}
