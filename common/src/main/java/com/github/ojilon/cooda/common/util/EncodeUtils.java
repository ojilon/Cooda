/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Utils about encode/decode — Android facade over the pure <code>TextCodec</code>.
 *
 * <p>All the pure string/byte logic (Base64, binary, HTML, URL) moved to
 * {@link com.github.ojilon.cooda.logic.text.TextCodec} in {@code :modules:logic-core},
 * where it is Android-free and unit-tested. This class keeps the original public
 * API and only keeps the one Android-dependent piece: HTML entity decoding, which
 * uses {@code android.text.Html}.
 */
package com.github.ojilon.cooda.common.util;

import android.os.Build;
import android.text.Html;

import androidx.annotation.Nullable;

import com.github.ojilon.cooda.logic.text.TextCodec;

/**
 * <pre>
 *     original author: Blankj
 *     desc  : utils about encode
 * </pre>
 */
public final class EncodeUtils {

    private EncodeUtils() {
        throw new UnsupportedOperationException("u can't instantiate me...");
    }

    /** @see TextCodec#base64Decode(String) */
    public static byte[] base64Decode(String input) {
        return TextCodec.base64Decode(input);
    }

    /** @see TextCodec#base64Decode(byte[]) */
    public static byte[] base64Decode(byte[] input) {
        return TextCodec.base64Decode(input);
    }

    /** @see TextCodec#base64Encode(String) */
    public static byte[] base64Encode(String input) {
        return TextCodec.base64Encode(input);
    }

    /** @see TextCodec#base64Encode(byte[]) */
    public static byte[] base64Encode(byte[] input) {
        return TextCodec.base64Encode(input);
    }

    /** @see TextCodec#base64Encode2String(byte[]) */
    public static String base64Encode2String(byte[] input) {
        return TextCodec.base64Encode2String(input);
    }

    /** @see TextCodec#binaryDecode(String) */
    public static String binaryDecode(String input) {
        return TextCodec.binaryDecode(input);
    }

    /** @see TextCodec#binaryEncode(String) */
    public static String binaryEncode(String input) {
        return TextCodec.binaryEncode(input);
    }

    /**
     * Decodes HTML entities. This is the only method that needs the Android
     * framework ({@code android.text.Html}); it produces a styled CharSequence.
     */
    @Nullable
    public static CharSequence htmlDecode(String input) {
        if (input == null || input.length() == 0) return "";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY);
        } else {
            return Html.fromHtml(input);
        }
    }

    /** @see TextCodec#htmlEncode(CharSequence) */
    public static String htmlEncode(CharSequence input) {
        return TextCodec.htmlEncode(input);
    }

    /** @see TextCodec#urlDecode(String) */
    public static String urlDecode(String input) {
        return TextCodec.urlDecode(input);
    }

    /** @see TextCodec#urlDecode(String, String) */
    public static String urlDecode(String input, String charsetName) {
        return TextCodec.urlDecode(input, charsetName);
    }

    /** @see TextCodec#urlEncode(String) */
    public static String urlEncode(String input) {
        return TextCodec.urlEncode(input);
    }

    /** @see TextCodec#urlEncode(String, String) */
    public static String urlEncode(String input, String charsetName) {
        return TextCodec.urlEncode(input, charsetName);
    }
}
