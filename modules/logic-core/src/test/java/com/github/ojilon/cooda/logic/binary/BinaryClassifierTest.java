package com.github.ojilon.cooda.logic.binary;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class BinaryClassifierTest {

    private static final BinaryClassifier DEFAULT = new BinaryClassifier();

    @Test
    public void plainTextIsNotBinary() {
        byte[] sample = "hello world\nsecond line".getBytes(StandardCharsets.UTF_8);
        assertFalse(DEFAULT.isBinary(sample, sample.length, "notes.txt"));
    }

    @Test
    public void pngMagicIsBinary() {
        byte[] sample = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        assertTrue(DEFAULT.isBinary(sample, sample.length, "image.bin"));
    }

    @Test
    public void strictPolicyHonoursFixedTextTable() {
        // Old TEXT_FILE_EXTENSIONS entries were prefixed "msg_", so nothing matched;
        // now "py" matches and the strict policy short-circuits to "not binary".
        byte[] pngHeader = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47};
        assertFalse(DEFAULT.isBinary(pngHeader, pngHeader.length, "script.py", true));
        // Without the strict policy the magic number (+6) wins.
        assertTrue(DEFAULT.isBinary(pngHeader, pngHeader.length, "script.py", false));
    }

    @Test
    public void strictPolicyHonoursBinaryExtensions() {
        byte[] text = "not really a png".getBytes(StandardCharsets.UTF_8);
        assertTrue(DEFAULT.isBinary(text, text.length, "fake.png", true));
    }

    @Test
    public void invalidAggressivenessIsRejected() {
        try {
            new BinaryClassifier(1.5);
            throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            new BinaryClassifier(-0.1);
            throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    @Test
    public void thresholdInterpolatesWithAggressiveness() {
        assertEquals(6, DEFAULT.threshold());
        assertEquals(3, new BinaryClassifier(0.5).threshold());
        assertEquals(1, new BinaryClassifier(1.0).threshold());
    }

    @Test
    public void extensionOfHandlesPaths() {
        assertEquals("zip", BinaryClassifier.extensionOf("/a/b/file.zip"));
        assertEquals("", BinaryClassifier.extensionOf("/a/b/file"));
        assertEquals("", BinaryClassifier.extensionOf("dir.with.dot/file"));
    }

    @Test
    public void utf8SampleAcceptsAccentedText() {
        byte[] sample = "héllo wörld 日本語".getBytes(StandardCharsets.UTF_8);
        assertTrue(BinaryClassifier.isUtf8Sample(sample, sample.length));
        byte[] broken = new byte[] {(byte) 0xC3, 0x28};
        assertFalse(BinaryClassifier.isUtf8Sample(broken, broken.length));
    }
}
