/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Compare the <strong>names</strong> of two {@link MetaDocument} for order.
 *
 * <p>Pure logic. A candidate for eventual reimplementation in Odin.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.io.comparator}
 * to {@code com.github.ojilon.cooda.common.io.comparator}.
 */

package com.github.ojilon.cooda.common.io.comparator;

import androidx.annotation.NonNull;

import com.github.ojilon.cooda.common.models.MetaDocument;

import org.apache.commons.io.IOCase;

import java.util.Comparator;

/**
 * Compare the <strong>names</strong> of two {@link MetaDocument} for order (see {@link
 * MetaDocument#getName()}).
 *
 * <p>This comparator can be used to sort lists or arrays of documents by their name either in a
 * case-sensitive, case-insensitive or system dependent case-sensitive way. A number of singleton
 * instances are provided for the various case sensitivity options (using {@link IOCase}) and the
 * reverse of those options.
 *
 * @author Etido Peter
 */
public class NameComparator extends AbstractComparator<MetaDocument> {

    public static final Comparator<MetaDocument> SENSITIVE = newInstance(IOCase.SENSITIVE);
    public static final Comparator<MetaDocument> SENSITIVE_REVERSE =
        SENSITIVE.reversed();
    public static final Comparator<MetaDocument> INSENSITIVE = newInstance(IOCase.INSENSITIVE);
    public static final Comparator<MetaDocument> INSENSITIVE_REVERSE =
        INSENSITIVE.reversed();
    public static final Comparator<MetaDocument> SYSTEM = newInstance(IOCase.SYSTEM);
    public static final Comparator<MetaDocument> SYSTEM_REVERSE = SYSTEM.reversed();
    private final IOCase ioCase;

    public NameComparator(IOCase ioCase) {
        this.ioCase = IOCase.value(ioCase, IOCase.SENSITIVE);
    }

    @Override
    public int compare(MetaDocument o1, MetaDocument o2) {
        return ioCase.checkCompareTo(o1.getName(), o2.getName());
    }

    @NonNull
    @Override
    public String toString() {
        return super.toString() + "[ioCase=" + ioCase + "]";
    }

    public static NameComparator newInstance(IOCase ioCase) {
        return new NameComparator(ioCase);
    }
}
