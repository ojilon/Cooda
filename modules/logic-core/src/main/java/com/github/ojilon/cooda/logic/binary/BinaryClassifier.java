/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure-Java binary/text classifier, extracted from
 * {@code com.eup.codeopsstudio.util.BinaryFileChecker}.
 *
 * <p>No Android types are used here: the class works on a byte sample plus
 * file-name metadata, so it runs on a plain JVM (unit tests, tools) and on
 * Android alike.
 *
 * <h2>What changed vs. the original BinaryFileChecker</h2>
 * <ul>
 *   <li><b>Scoring is unchanged</b>: magic number (+6), entropy (+4 scaled by
 *       sample size), binary content (+2), binary extension (+1), compared
 *       against an interpolated threshold ({@code round(6 * (1 - aggressiveness))}, min 1).</li>
 *   <li><b>Bug fix:</b> {@code setAggressiveness()} now validates the argument
 *       (the original checked its own field, so an invalid value was accepted).</li>
 *   <li><b>Bug fix:</b> the text-extension table no longer carries the stray
 *       {@code msg_} prefix (see {@link BinaryTables}), so the strict policy's
 *       "known text extension" exit actually works.</li>
 *   <li><b>Bug fix:</b> {@code containsBinaryContent()} only scans the bytes
 *       actually read from the file, not the whole (zero-filled) buffer.</li>
 *   <li><b>Performance:</b> per-byte charset detection used to allocate a
 *       juniversalchardet detector for every suspicious byte; the charset is
 *       now resolved once per sample through a pluggable
 *       {@link CharsetProbe} (default: UTF-8 assumption, see
 *       {@link #isUtf8Sample(byte[], int)}).</li>
 *   <li><b>Immutable state:</b> the classifier is a value object. The old
 *       static {@code detectionAggressiveness} global is replaced by an
 *       instance field; the Android facade keeps a single shared instance.</li>
 * </ul>
 */
package com.github.ojilon.cooda.logic.binary;

import java.util.Objects;

public final class BinaryClassifier {

    /** Default number of bytes read from the start of a file for classification. */
    public static final int DEFAULT_SAMPLE_SIZE = 4096;

    private static final int BYTE_MASK = 0xFF;
    private static final double ENTROPY_THRESHOLD = 6.5;
    private static final int MAGIC_NUMBER_WEIGHT = 6;
    private static final int ENTROPY_WEIGHT = 4;
    private static final int BINARY_CONTENT_WEIGHT = 2;
    private static final int FILE_EXTENSION_WEIGHT = 1;
    private static final int WEIGHT_THRESHOLD = 6;

    private static final int HORIZONTAL_TAB = 0x09;
    private static final int BACKSPACE = 0x08;
    private static final int LINE_FEED = 0x0A;
    private static final int CARRIAGE_RETURN = 0x0D;
    private static final int SHIFT_OUT = 0x0E;
    private static final int SPACE = 0x20;
    private static final int TILDE = 0x7E;
    private static final int DELETE = 0x7F;

    /** Pre-parsed magic numbers so hex parsing does not run for every file. */
    private static final byte[][] MAGIC_BYTES = parseMagicNumbers();

    /**
     * Decides whether a suspicious byte belongs to a multi-byte text encoding
     * (instead of being raw binary data). Implementations may delegate to
     * ICU/juniversalchardet on Android; the default only understands UTF-8.
     */
    @FunctionalInterface
    public interface CharsetProbe {
        CharsetProbe UTF8 = BinaryClassifier::isUtf8Sample;

        /**
         * @param sample the bytes read from the file (length = bytesRead)
         * @return {@code true} when the sample looks like text in a known
         *     charset, i.e. bytes in the 0x80..0xFF range are acceptable
         */
        boolean isTextInKnownCharset(byte[] sample, int bytesRead);
    }

    private final double aggressiveness;
    private final CharsetProbe charsetProbe;

    public BinaryClassifier() {
        this(0.0, CharsetProbe.UTF8);
    }

    public BinaryClassifier(double aggressiveness) {
        this(aggressiveness, CharsetProbe.UTF8);
    }

    public BinaryClassifier(double aggressiveness, CharsetProbe charsetProbe) {
        if (aggressiveness < 0.0 || aggressiveness > 1.0 || Double.isNaN(aggressiveness)) {
            throw new IllegalArgumentException(
                "Aggressiveness must be between 0.0 and 1.0 inclusive. Got: " + aggressiveness);
        }
        this.aggressiveness = aggressiveness;
        this.charsetProbe = Objects.requireNonNull(charsetProbe, "charsetProbe");
    }

    public double aggressiveness() {
        return aggressiveness;
    }

    /** Returns a copy with a different aggressiveness (this class is immutable). */
    public BinaryClassifier withAggressiveness(double newAggressiveness) {
        return new BinaryClassifier(newAggressiveness, charsetProbe);
    }

    /** Returns a copy that uses the given charset probe. */
    public BinaryClassifier withCharsetProbe(CharsetProbe probe) {
        return new BinaryClassifier(aggressiveness, probe);
    }

    /**
     * Classifies a file sample using the default policy.
     *
     * @param sample the first bytes of the file
     * @param bytesRead how many bytes of {@code sample} are valid
     * @param fileName the file name (used for the extension heuristics)
     * @return {@code true} when the sample is more likely binary than text
     */
    public boolean isBinary(byte[] sample, int bytesRead, String fileName) {
        return isBinary(sample, bytesRead, fileName, false);
    }

    /**
     * Classifies a file sample.
     *
     * @param sample the first bytes of the file (may be longer than bytesRead)
     * @param bytesRead number of valid bytes in {@code sample}; negative means empty
     * @param fileName file name or path, used only to extract the extension
     * @param strictPolicy when true, a known binary extension wins immediately and
     *     a known text extension wins immediately, before content is inspected
     */
    public boolean isBinary(byte[] sample, int bytesRead, String fileName, boolean strictPolicy) {
        String extension = extensionOf(fileName);
        if (strictPolicy) {
            if (BinaryTables.containsIgnoreCase(BinaryTables.BINARY_FILE_FORMATS, extension)) {
                return true;
            }
            if (BinaryTables.containsIgnoreCase(BinaryTables.TEXT_FILE_EXTENSIONS, extension)) {
                return false;
            }
        }

        if (sample == null || bytesRead < 0) {
            return false; // empty file: treat as text, like the original
        }
        int length = Math.min(bytesRead, sample.length);
        if (length == 0) {
            return false;
        }

        int score = 0;

        if (hasMagicNumber(sample, length)) {
            score += MAGIC_NUMBER_WEIGHT;
        }
        if (hasHighEntropy(sample, length)) {
            double weightFactor = Math.min(1.0, length / 256.0);
            score += (int) (ENTROPY_WEIGHT * weightFactor);
        }
        if (containsBinaryContent(sample, length)) {
            score += BINARY_CONTENT_WEIGHT;
        }
        if (BinaryTables.containsIgnoreCase(BinaryTables.BINARY_FILE_FORMATS, extension)) {
            score += FILE_EXTENSION_WEIGHT;
        }

        return score >= threshold();
    }

    /** Threshold after aggressiveness interpolation, never below 1. */
    public int threshold() {
        double rawThreshold = WEIGHT_THRESHOLD * (1.0 - aggressiveness);
        int adjusted = (int) Math.round(rawThreshold);
        return Math.max(1, adjusted);
    }

    private boolean hasHighEntropy(byte[] sample, int length) {
        int[] frequency = new int[256];
        int sampleSize = Math.min(length, DEFAULT_SAMPLE_SIZE);
        for (int i = 0; i < sampleSize; i++) {
            frequency[sample[i] & BYTE_MASK]++;
        }
        double entropy = 0.0;
        for (int freq : frequency) {
            if (freq > 0) {
                double p = (double) freq / sampleSize;
                entropy -= p * (Math.log(p) / Math.log(2));
            }
        }
        return entropy >= ENTROPY_THRESHOLD;
    }

    private boolean containsBinaryContent(byte[] sample, int length) {
        boolean textInKnownCharset = false;
        boolean probeComputed = false;

        for (int i = 0; i < length; i++) {
            int unsigned = sample[i] & BYTE_MASK;
            boolean withHighByteRange = unsigned >= 0x80;

            if (unsigned == 0x00) {
                return true; // NUL byte: binary
            }
            if (unsigned == HORIZONTAL_TAB
                || unsigned == BACKSPACE
                || unsigned == LINE_FEED
                || unsigned == CARRIAGE_RETURN
                || unsigned == SHIFT_OUT) {
                continue; // allowed control characters in text
            }
            if (unsigned >= SPACE && unsigned <= TILDE) {
                continue; // printable ASCII
            }
            if (withHighByteRange) {
                if (!probeComputed) {
                    textInKnownCharset = charsetProbe.isTextInKnownCharset(sample, length);
                    probeComputed = true;
                }
                if (textInKnownCharset) {
                    continue;
                }
                return true; // high byte outside any text encoding
            }
            if (unsigned == DELETE) {
                return true;
            }
            if (unsigned >= 0x01 && unsigned <= 0x1F) {
                return true; // other non-printable control characters
            }
        }
        return false;
    }

    private static boolean hasMagicNumber(byte[] sample, int length) {
        for (byte[] magic : MAGIC_BYTES) {
            if (startsWith(sample, length, magic)) {
                return true;
            }
        }
        return false;
    }

    private static boolean startsWith(byte[] sample, int length, byte[] magic) {
        if (length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if ((sample[i] & BYTE_MASK) != (magic[i] & BYTE_MASK)) {
                return false;
            }
        }
        return true;
    }

    private static byte[][] parseMagicNumbers() {
        String[] raw = BinaryTables.FILE_MAGIC_NUMBERS;
        byte[][] parsed = new byte[raw.length][];
        for (int i = 0; i < raw.length; i++) {
            parsed[i] = hexToBytes(raw[i]);
        }
        return parsed;
    }

    /** Parses a hex string like {@code "50 4B 03 04"} into bytes. */
    public static byte[] hexToBytes(String hexWithSpaces) {
        String[] parts = hexWithSpaces.trim().split("\\s+");
        byte[] data = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            data[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return data;
    }

    /**
     * Extracts a lower-case extension without the dot, or {@code ""}.
     *
     * <p>Mirrors {@code FileUtil.getFileExtension(String)} so classification
     * results stay byte-for-byte compatible with the original behaviour.
     */
    public static String extensionOf(String fileNameOrPath) {
        if (fileNameOrPath == null || fileNameOrPath.isBlank()) {
            return "";
        }
        int lastDot = fileNameOrPath.lastIndexOf('.');
        int lastSep = Math.max(fileNameOrPath.lastIndexOf('/'), fileNameOrPath.lastIndexOf('\\'));
        if (lastDot == -1 || lastSep >= lastDot) {
            return "";
        }
        return fileNameOrPath.substring(lastDot + 1).toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Minimal UTF-8 validity check for a byte sample.
     *
     * <p>Not a full validator: it accepts well-formed UTF-8 sequences and rejects
     * stray continuation bytes, truncated sequences and overlong-looking starts.
     * That is enough to treat western text (e.g. "é", CJK) as text while
     * classifying random high-entropy data as binary.
     */
    public static boolean isUtf8Sample(byte[] sample, int bytesRead) {
        int i = 0;
        int limit = Math.min(bytesRead, sample.length);
        while (i < limit) {
            int b = sample[i] & 0xFF;
            if (b < 0x80) {
                i++;
                continue;
            }
            int continuation;
            if ((b & 0xE0) == 0xC0) {
                if (b < 0xC2) {
                    return false; // overlong
                }
                continuation = 1;
            } else if ((b & 0xF0) == 0xE0) {
                continuation = 2;
            } else if ((b & 0xF8) == 0xF0) {
                if (b > 0xF4) {
                    return false;
                }
                continuation = 3;
            } else {
                return false;
            }
            if (i + continuation >= limit) {
                // Sequence cut by the sample boundary: tolerate it (the file may continue).
                return true;
            }
            for (int k = 1; k <= continuation; k++) {
                if ((sample[i + k] & 0xC0) != 0x80) {
                    return false;
                }
            }
            i += continuation + 1;
        }
        return true;
    }
}
