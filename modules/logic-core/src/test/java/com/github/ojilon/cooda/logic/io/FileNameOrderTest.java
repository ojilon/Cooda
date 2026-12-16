/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 */
package com.github.ojilon.cooda.logic.io;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FileNameOrderTest {

    private static final FileNameOrder.Entry FILE_A =
        new FileNameOrder.Entry("alpha.txt", false);
    private static final FileNameOrder.Entry FILE_B =
        new FileNameOrder.Entry("Beta.txt", false);
    private static final FileNameOrder.Entry DIR_A =
        new FileNameOrder.Entry("alpha-dir", true);
    private static final FileNameOrder.Entry DIR_Z =
        new FileNameOrder.Entry("zeta-dir", true);

    @Test
    public void insensitiveModeIgnoresCase() {
        FileNameOrder order = new FileNameOrder(false, FileNameOrder.CaseMode.INSENSITIVE);
        assertEquals(0, order.compareNames("File", "file"));
        assertTrue(order.compareNames("alpha", "beta") < 0);
    }

    @Test
    public void sensitiveModeRespectsCase() {
        FileNameOrder order = new FileNameOrder(false, FileNameOrder.CaseMode.SENSITIVE);
        assertTrue(order.compareNames("Beta", "alpha") < 0); // 'B' (66) < 'a' (97)
    }

    @Test
    public void directoriesFirstGroupsDirsBeforeFiles() {
        FileNameOrder order = new FileNameOrder(true, FileNameOrder.CaseMode.INSENSITIVE);
        assertTrue(order.compare(DIR_Z, FILE_A) < 0);
        assertTrue(order.compare(FILE_A, DIR_Z) > 0);
        assertEquals(0, order.compare(DIR_A, DIR_A));
        assertTrue(order.compare(DIR_A, DIR_Z) < 0);
    }

    @Test
    public void nullNamesSortFirstWithoutThrowing() {
        FileNameOrder order = new FileNameOrder(false, FileNameOrder.CaseMode.INSENSITIVE);
        assertTrue(order.compareNames(null, "anything") < 0);
        assertEquals(0, order.compareNames(null, null));
        assertTrue(order.compareNames("anything", null) > 0);
    }

    @Test
    public void entriesCompareByNameWhenSameKind() {
        FileNameOrder order = new FileNameOrder(true, FileNameOrder.CaseMode.INSENSITIVE);
        assertTrue(order.compare(FILE_A, FILE_B) < 0);
    }

    @Test
    public void foldLowerCasesForDisplay() {
        assertEquals("alpha.txt", FileNameOrder.fold("Alpha.TXT"));
        assertEquals("", FileNameOrder.fold(null));
    }
}
