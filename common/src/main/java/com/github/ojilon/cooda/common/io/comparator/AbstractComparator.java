/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Abstract {@link java.util.Comparator} which provides sorting for typed-object arrays and lists.
 *
 * <p>Pure logic (no Android framework types). A candidate for eventual
 * reimplementation in Odin under {@code native/odin/}, since it maps cleanly
 * to Odin comparison procedures.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.io.comparator}
 * to {@code com.github.ojilon.cooda.common.io.comparator}.
 */

package com.github.ojilon.cooda.common.io.comparator;

import androidx.annotation.NonNull;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Abstract {@link Comparator} which provides sorting for typed-object arrays and list.
 *
 * <p>Modern Java (21+) alternative for reversing: use {@link Comparator#reversed()}
 * instead of {@link ReverseComparator}.
 *
 * @author Etido Peter
 */
public abstract class AbstractComparator<T> implements Comparator<T> {

    @NonNull
    @Override
    public String toString() {
        return getClass().getSimpleName();
    }

    public T[] sort(T[] types) {
        if (types != null) {
            Arrays.sort(types, this);
        }
        return types;
    }

    public List<T> sort(List<T> types) {
        if (types != null) {
            types.sort(this);
        }
        return types;
    }
}
