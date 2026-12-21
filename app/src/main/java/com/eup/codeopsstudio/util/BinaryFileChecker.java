/*
 * This file is part of CodeOps Studio.
 * CodeOps Studio - Code anywhere anytime
 * https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see https://www.gnu.org/licenses/
 *
 * If you have more questions, feel free to message Etido Peter if you have any
 * questions or need additional information. Email: euptron@gmail.com
 */

package com.eup.codeopsstudio.util;

import androidx.annotation.NonNull;

import com.github.ojilon.cooda.logic.binary.BinaryClassifier;
import com.github.ojilon.cooda.logic.binary.BinaryTables;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Utility class to determine whether a file contains binary data.
 *
 * <p>Thin Android/IO facade over {@link BinaryClassifier} (pure Java, in
 * {@code :modules:logic-core}). All classification rules and weights live there;
 * this class only reads the first bytes of a {@link File} and keeps the public
 * API used by the app ({@link #isBinaryFile(File)}, {@link #setAggressiveness(double)},
 * {@link #FILE_MAGIC_NUMBERS}, {@link #BINARY_FILE_FORMATS}, {@link #TEXT_FILE_EXTENSIONS}).
 *
 * <p><b>Changes vs. before:</b> the previous static helper duplicated the
 * classifier logic and had three bugs — the text-extension table carried a
 * stray {@code msg_} prefix (so it never matched), {@code setAggressiveness}
 * checked its own field instead of the argument, and {@code containsBinaryContent}
 * scanned the whole buffer rather than the bytes actually read. All three are
 * fixed in the extracted core (see {@link BinaryClassifier}); the charset probe
 * now uses the app's {@link EncodingDetector} so behaviour for non-UTF-8 text
 * is preserved.
 *
 * @author Etido Peter
 */
public class BinaryFileChecker {

    /** File magic numbers (hex, space separated), shared with the pure classifier. */
    public static final String[] FILE_MAGIC_NUMBERS = BinaryTables.FILE_MAGIC_NUMBERS;

    /** Binary file extensions, shared with the pure classifier. */
    public static final String[] BINARY_FILE_FORMATS = BinaryTables.BINARY_FILE_FORMATS;

    /** Text file extensions (msg_ prefix bug fixed), shared with the pure classifier. */
    public static final String[] TEXT_FILE_EXTENSIONS = BinaryTables.TEXT_FILE_EXTENSIONS;

    private static final int MAX_READ_BYTES = BinaryClassifier.DEFAULT_SAMPLE_SIZE;

    /**
     * Single shared classifier instance for the app. Its aggressiveness is set
     * once at startup by {@code IdeApplication} ({@code setAggressiveness(0.1)});
     * classification itself is stateless (only reads the sample).
     */
    private static volatile BinaryClassifier classifier = new BinaryClassifier(0.0, charsetProbe());

    private BinaryFileChecker() {
        // hide constructor
    }

    /**
     * Charset probe backed by the app's juniversalchardet-based {@link EncodingDetector}.
     * If the sample is detected as UTF-8, high bytes (0x80–0xFF) are accepted as text.
     */
    private static BinaryClassifier.CharsetProbe charsetProbe() {
        return (sample, bytesRead) -> {
            if (bytesRead <= 0) {
                return true;
            }
            Charset detected = EncodingDetector.detectFileEncoding(sample, bytesRead);
            return Objects.equals(detected, StandardCharsets.UTF_8);
        };
    }

    public static boolean isBinaryFile(File file) throws IOException {
        return isBinaryFile(file, false, MAX_READ_BYTES);
    }

    /**
     * Determines whether a file is binary.
     *
     * @param file the file to analyze
     * @param useStrictPolicy whether to trust the extension tables before content
     * @param bufferSize number of bytes to read from the file for analysis
     * @return true if the file is likely binary, false otherwise
     * @throws IOException if an I/O error occurs while reading the file
     */
    public static boolean isBinaryFile(File file, boolean useStrictPolicy, final int bufferSize)
        throws IOException {
        if (file == null || file.isDirectory() || !file.exists()) {
            throw new IllegalArgumentException(
                "Provided file is either invalid, a directory, or does not exist");
        }
        return isBinaryFile(new FileInputStream(file), file.getName(), useStrictPolicy, bufferSize);
    }

    /**
     * Stream-based variant used for SAF documents opened through a ContentResolver. The stream
     * is always closed by this method.
     */
    public static boolean isBinaryFile(InputStream inputStream, String fileName,
        boolean useStrictPolicy, final int bufferSize) throws IOException {
        if (inputStream == null) {
            throw new IllegalArgumentException("Provided input stream is null");
        }
        String name = fileName != null ? fileName : "";
        BinaryClassifier current = classifier;
        String extension = BinaryClassifier.extensionOf(name);
        if (useStrictPolicy) {
            if (BinaryTables.containsIgnoreCase(BinaryTables.BINARY_FILE_FORMATS, extension)) {
                return true;
            }
            if (BinaryTables.containsIgnoreCase(BinaryTables.TEXT_FILE_EXTENSIONS, extension)) {
                return false; // flag as non-binary
            }
        }

        int sampleSize = Math.max(1, bufferSize);
        byte[] buffer = new byte[sampleSize];
        int bytesRead;
        try (InputStream in = inputStream) {
            bytesRead = in.read(buffer, 0, sampleSize);
        }
        if (bytesRead < 0) {
            return false; // empty file
        }
        return current.isBinary(buffer, bytesRead, name, false);
    }

    /**
     * Sets the aggressiveness level for binary detection.
     *
     * @param aggressivenessValue 0.0 (very strict) to 1.0 (very tolerant)
     * @throws IllegalArgumentException if the value is outside [0, 1]
     */
    public static void setAggressiveness(double aggressivenessValue) {
        if (aggressivenessValue < 0.0 || aggressivenessValue > 1.0
            || Double.isNaN(aggressivenessValue)) {
            throw new IllegalArgumentException(
                "Aggressiveness must be between 0.0 and 1.0 inclusive. Got: " + aggressivenessValue);
        }
        classifier = classifier.withAggressiveness(aggressivenessValue);
    }

    public static double getAggressiveness() {
        return classifier.aggressiveness();
    }
}
