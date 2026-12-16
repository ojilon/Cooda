/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure text codecs (Base64, binary, HTML entities, URL), extracted from
 * {@code com.github.ojilon.cooda.common.util.EncodeUtils}.
 *
 * <p>No Android types: uses {@link java.util.Base64} instead of
 * {@code android.util.Base64}, so the same code runs on the JVM and Android.
 * Semantics preserved:
 * <ul>
 *   <li>null/empty input → empty output (never {@code null});</li>
 *   <li>Base64 is padded and never line-wrapped (Android {@code NO_WRAP});
 *       whitespace in input is ignored and missing padding is added on decode;</li>
 *   <li>binary encoding: each UTF-16 code unit becomes its binary digits,
 *       space separated;</li>
 *   <li>URL decoding preserves '+' as a literal plus (the original rewrote
 *       '+' to {@code %2B} before decoding, meaning form-encoded spaces are
 *       NOT decoded — kept for behavioural compatibility);</li>
 *   <li>malformed percent escapes are rewritten to {@code %25} before decoding.</li>
 * </ul>
 */
package com.github.ojilon.cooda.logic.text;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;

public final class TextCodec {

    private static final Pattern INVALID_PERCENT = Pattern.compile("%(?![0-9a-fA-F]{2})");
    private static final Pattern PLUS = Pattern.compile("\\+");

    private TextCodec() {
    }

    // ---------------------------------------------------------------- Base64

    /**
     * Decodes Base64 text to bytes; returns an empty array for null/blank input.
     * Whitespace and missing trailing padding are tolerated, like Android's
     * {@code Base64.decode(input, Base64.NO_WRAP)}.
     */
    public static byte[] base64Decode(String input) {
        if (input == null || input.isEmpty()) {
            return new byte[0];
        }
        return Base64.getDecoder().decode(pad(stripWhitespace(input)));
    }

    /** Decodes Base64 bytes to bytes; returns an empty array for null/empty input. */
    public static byte[] base64Decode(byte[] input) {
        if (input == null || input.length == 0) {
            return new byte[0];
        }
        return base64Decode(new String(input, StandardCharsets.US_ASCII));
    }

    /** Encodes a String as Base64 bytes (UTF-8). */
    public static byte[] base64Encode(String input) {
        return base64Encode(input.getBytes(StandardCharsets.UTF_8));
    }

    /** Encodes bytes as Base64 bytes (padded, no line wrapping — Android {@code NO_WRAP}). */
    public static byte[] base64Encode(byte[] input) {
        if (input == null || input.length == 0) {
            return new byte[0];
        }
        return Base64.getEncoder().encode(input);
    }

    /** Encodes bytes as a Base64 string (padded, no line wrapping — Android {@code NO_WRAP}). */
    public static String base64Encode2String(byte[] input) {
        if (input == null || input.length == 0) {
            return "";
        }
        return Base64.getEncoder().encodeToString(input);
    }

    private static String pad(String s) {
        int rem = s.length() % 4;
        if (rem == 0) {
            return s;
        }
        if (rem == 1) {
            throw new IllegalArgumentException("Invalid Base64 length: " + s.length());
        }
        StringBuilder sb = new StringBuilder(s);
        for (int i = rem; i < 4; i++) {
            sb.append('=');
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- Binary

    /** Decodes a space-separated binary string ("1001000 1101001") back to chars. */
    public static String binaryDecode(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String[] splits = input.split(" ");
        StringBuilder sb = new StringBuilder(splits.length);
        for (String split : splits) {
            if (split.isEmpty()) {
                continue;
            }
            sb.append((char) Integer.parseInt(split, 2));
        }
        return sb.toString();
    }

    /** Encodes each char as its binary digits, space separated. */
    public static String binaryEncode(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(Integer.toBinaryString(input.charAt(i)));
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- HTML

    /** Encodes {@code < > & ' "} as HTML entities. */
    public static String htmlEncode(CharSequence input) {
        if (input == null || input.length() == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '&' -> sb.append("&amp;");
                case '\'' -> sb.append("&#39;");
                case '"' -> sb.append("&quot;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- URL

    /** Percent-encodes using UTF-8. */
    public static String urlEncode(String input) {
        return urlEncode(input, "UTF-8");
    }

    /**
     * Percent-encodes using the given charset. Unlike {@code URLEncoder}, a space
     * becomes {@code +} (java.net.URLEncoder behaviour, unchanged from the original).
     */
    public static String urlEncode(String input, String charsetName) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        try {
            return java.net.URLEncoder.encode(input, charsetName);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }

    /** Percent-decodes using UTF-8 (see class notes about '+' handling). */
    public static String urlDecode(String input) {
        return urlDecode(input, "UTF-8");
    }

    /**
     * Percent-decodes using the given charset. Malformed escapes become literal
     * {@code %}; '+' stays a literal plus (original Cooda behaviour).
     */
    public static String urlDecode(String input, String charsetName) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        try {
            String safeInput = INVALID_PERCENT.matcher(input).replaceAll("%25");
            safeInput = PLUS.matcher(safeInput).replaceAll("%2B");
            return java.net.URLDecoder.decode(safeInput, charsetName);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }

    // --------------------------------------------------------------- helpers

    private static String stripWhitespace(String s) {
        if (s.indexOf('\n') < 0 && s.indexOf('\r') < 0 && s.indexOf(' ') < 0 && s.indexOf('\t') < 0) {
            return s;
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!Character.isWhitespace(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Resolves a charset name, falling back to UTF-8 (mirrors EncodingDetector#findEncoding). */
    public static Charset charsetOrUtf8(String name) {
        if (name == null) {
            return StandardCharsets.UTF_8;
        }
        try {
            return Charset.forName(name.trim());
        } catch (RuntimeException e) {
            return StandardCharsets.UTF_8;
        }
    }
}
