/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Default {@link java.util.Comparator} provides a foundation to build upon.
 *
 * <p>Pure logic. A candidate for eventual reimplementation in Odin.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.io.comparator}
 * to {@code com.github.ojilon.cooda.common.io.comparator}.
 */

package com.github.ojilon.cooda.common.io.comparator;

import java.util.Comparator;

/**
 * Default {@link Comparator} provides a foundation to build upon.
 *
 * @param <T> the type of objects that may be compared or sorted by this comparator
 * @author Etido Peter
 */
public class DefaultComparator extends AbstractComparator<Object> {

    public static final Comparator<Object> DEFAULT_COMPARATOR = new DefaultComparator();
    public static final Comparator<Object> DEFAULT_REVERSE =
        DEFAULT_COMPARATOR.reversed();

    public DefaultComparator() {
        // empty
    }

    /**
     * Compares two arguments for order, returns a negative integer, zero, or a positive integer as
     * the first argument == null & the second != null, and second either == null or not, or != null
     * and the second == null.
     *
     * @param o1 the first object to be compared.
     * @param o2 the second object to be compared.
     * @return a negative integer, zero, or a positive integer as the first argument == null and the
     * second != null equal to, or != null and the second == null.
     * @throws ClassCastException if the arguments' types prevent them from being compared by this
     *                            comparator.
     */
    @Override
    public int compare(Object o1, Object o2) {
        if (o1 == null && o2 != null) {
            return -1;
        } else if (likeTerms(o1, o2)) {
            return 0;
        } else {
            return 1;
        }
    }

    private static boolean likeTerms(Object a, Object b) {
        return a != null && b != null || a == null && b == null;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName();
    }
}
