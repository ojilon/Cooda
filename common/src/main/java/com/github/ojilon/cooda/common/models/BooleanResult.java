/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Functional interface that returns a boolean value once the input is processed.
 *
 * <p>Already a functional interface (single abstract method {@link #process});
 * {@link java.lang.FunctionalInterface} annotation added to make the intent
 * explicit and to enable lambda usage.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.models}
 * to {@code com.github.ojilon.cooda.common.models}.
 */

package com.github.ojilon.cooda.common.models;

import java.util.function.Function;

/**
 * An interface that returns a boolean value once the input is processed.
 *
 * @param <I> the input data type to
 * @author Etido Peter
 */
@FunctionalInterface
public interface BooleanResult<I> {

    /**
     * Processes the given input and returns a boolean result.
     *
     * @param input the input data to process
     * @return {@code true} if the input passes the check, {@code false} otherwise
     */
    boolean process(I input);

    /**
     * Convenience adapter: wraps a {@link BooleanResult} as a {@link Function}
     * returning {@link java.lang.Boolean}.
     *
     * @param <I> the input type
     * @return a function that applies this result and returns a boxed Boolean
     */
    default Function<I, Boolean> asFunction() {
        return input -> process(input);
    }
}
