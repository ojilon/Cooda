package com.github.ojilon.cooda.logic.text;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class TextCodecTest {

    @Test
    public void base64RoundTrip() {
        byte[] data = "hello cooda".getBytes(StandardCharsets.UTF_8);
        String encoded = TextCodec.base64Encode2String(data);
        assertEquals("aGVsbG8gY29vZGE=", encoded);
        assertArrayEquals(data, TextCodec.base64Decode(encoded));
    }

    @Test
    public void base64ToleratesWhitespaceAndMissingPadding() {
        assertArrayEquals("hello cooda".getBytes(StandardCharsets.UTF_8),
            TextCodec.base64Decode("aGVsbG8g\nY29vZGE"));
    }

    @Test
    public void binaryRoundTrip() {
        String encoded = TextCodec.binaryEncode("hi");
        assertEquals("1101000 1101001", encoded);
        assertEquals("hi", TextCodec.binaryDecode(encoded));
    }

    @Test
    public void htmlEncodeEscapesSpecials() {
        assertEquals("&lt;a href=&quot;x&quot;&gt;&amp;&#39;&lt;/a&gt;",
            TextCodec.htmlEncode("<a href=\"x\">&'</a>"));
    }

    @Test
    public void urlDecodeKeepsPlusLiteral() {
        assertEquals("a+b", TextCodec.urlDecode("a+b"));
        assertEquals("a b", TextCodec.urlDecode("a%20b"));
        assertEquals("100%", TextCodec.urlDecode("100%"));
    }
}
