/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Reversed {@link java.util.Comparator} to compare two typed-objects using the delegate
 * {@link java.util.Comparator}.
 *
 * <p>Pure logic. In modern Java (21+), prefer {@link java.util.Comparator#reversed()}
 * over this wrapper class. This class is kept for backward compatibility and as
 * a reference for how reversal was done before {@code Comparator.reversed()}.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.io.comparator}
 * to {@code com.github.ojilon.cooda.common.io.comparator}.
 */

package com.github.ojilon.cooda.common.io.comparator;

import androidx.annotation.NonNull;

import java.util.Comparator;
import java.util.Objects;

/**
 * Reversed {@link Comparator} to compare two typed-objects using the delegate {@link Comparator}.
 *
 * @param <T> the type of objects that may be compared or sorted by this comparator
 * @author Etido Peter
 */
public class ReverseComparator<T> extends AbstractComparator<T> {

    private final Comparator<T> delegate;

    /**
     * Constructs an instance with the specified delegate {@link Comparator}.
     *
     * @param delegate The comparator to delegate to.
     */
    public ReverseComparator(Comparator<T> delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * Compares its two arguments for order. Returns a negative integer, zero, or a positive integer
     * as the first argument is less than, equal to, or greater than the second.
     *
     * @param o1 the first object to be compared.
     * @param o2 the second object to be compared.
     * @return a negative integer, zero, or a positive integer as the first argument is less than,
     * equal to, or greater than the second.
     */
    @Override
    public int compare(T o1, T o2) {
        return delegate.compare(o2, o1); // parameters switched round
    }

    /**
     * Returns the String representation of this typed comparator.
     *
     * @return String representation of this typed comparator.
     */
    @NonNull
    @Override
    public String toString() {
        return super.toString() + "[" + delegate + "]";
    }
}
