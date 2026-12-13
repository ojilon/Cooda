/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Sort and compares two {@link MetaDocument}.
 *
 * <p>Pure logic (no Android framework types directly, though MetaDocument wraps
 * Android types). A candidate for eventual reimplementation in Odin.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.io.comparator}
 * to {@code com.github.ojilon.cooda.common.io.comparator}.
 */

package com.github.ojilon.cooda.common.io.comparator;

import com.github.ojilon.cooda.common.models.MetaDocument;

import java.util.Comparator;

/**
 * Sort and compares two {@link MetaDocument}.
 *
 * @author Etido Peter
 */
public class DirectoryComparator extends AbstractComparator<MetaDocument> {

    public static final Comparator<MetaDocument> INSTANCE = new DirectoryComparator();
    public static final Comparator<MetaDocument> REVERSE = INSTANCE.reversed();

    public DirectoryComparator() {
        // empty
    }

    @Override
    public int compare(MetaDocument o1, MetaDocument o2) {
        return getType(o1) - getType(o2);
    }

    private static int getType(MetaDocument doc) {
        return doc.isDirectory() ? 1 : 2;
    }
}
