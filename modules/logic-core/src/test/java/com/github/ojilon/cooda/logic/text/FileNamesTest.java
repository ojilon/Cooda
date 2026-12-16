package com.github.ojilon.cooda.logic.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class FileNamesTest {

    @Test
    public void extensionRulesMatchOriginal() {
        assertEquals("zip", FileNames.extensionOf("/sdcard/a.zip"));
        assertEquals("", FileNames.extensionOf("/sdcard/a"));
        assertEquals("", FileNames.extensionOf("/sdcard.bak/a"));
        assertEquals("gz", FileNames.extensionLower("/sdcard/a.TAR.GZ"));
    }

    @Test
    public void nameWithoutExtensionStripsOnlyLastExtension() {
        // Same rule as FileUtil.getFileNameWithoutExtension: only the final dot segment goes.
        assertEquals("archive.tar", FileNames.nameWithoutExtension("/tmp/archive.tar.gz"));
        assertEquals("README", FileNames.nameWithoutExtension("README"));
        assertEquals("file", FileNames.nameWithoutExtension("dir/file"));
    }

    @Test
    public void findFreeNameAppendsCounter() {
        Set<String> existing = new HashSet<>();
        existing.add("notes.txt");
        existing.add("notes (2).txt");
        assertEquals("notes (3).txt", FileNames.findFreeName("notes.txt", existing::contains));
        assertEquals("fresh.txt", FileNames.findFreeName("fresh.txt", existing::contains));
    }

    @Test
    public void validTextFileCheckDoesNotThrow() {
        assertFalse(FileNames.isValidTextFile("photo.PNG"));
        assertTrue(FileNames.isValidTextFile("Main.java"));
    }
}
