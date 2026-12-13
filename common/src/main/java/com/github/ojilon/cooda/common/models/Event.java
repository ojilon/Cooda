/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Simple event wrapper around {@link BaseEvent}.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.models}
 * to {@code com.github.ojilon.cooda.common.models}.
 */

package com.github.ojilon.cooda.common.models;

/**
 * @param <T>
 * @author Etido Peter
 */
public class Event<T> extends BaseEvent<T> {

    /**
     * Constructor for Event.
     *
     * @param content The content of the event.
     */
    public Event(T content) {
        super(content);
    }
}
