/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Foundational event class.
 *
 * <p>Note: this class has mutable state ({@code hasBeenHandled}) so it
 * cannot be a Java {@code record}. It remains a class deliberately.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.models}
 * to {@code com.github.ojilon.cooda.common.models} as part of the
 * com.github.ojilon.cooda namespace migration.
 */

package com.github.ojilon.cooda.common.models;

/**
 * Foundational event class.
 *
 * @param <T> the event type to hold
 * @author Etido Peter
 */
public abstract class BaseEvent<T> {

    private final T content;
    private boolean hasBeenHandled = false;

    /**
     * Constructor for Event.
     *
     * @param content The content of the event.
     */
    public BaseEvent(T content) {
        this.content = content;
    }

    /**
     * Returns the content and prevents its use again.
     *
     * @return The content if not handled, otherwise null.
     */
    public T getContentIfNotHandled() {
        if (hasBeenHandled) {
            return null;
        } else {
            hasBeenHandled = true;
            return content;
        }
    }

    /**
     * Returns whether the event has been handled.
     */
    public final boolean getHasBeenHandled() {
        return hasBeenHandled;
    }

    /**
     * Returns the content, even if it's already been handled.
     *
     * @return The content.
     */
    public T peekContent() {
        return content;
    }
}
