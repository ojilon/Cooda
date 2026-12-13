/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Project event carrying a {@link java.io.File} as its payload.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.models}
 * to {@code com.github.ojilon.cooda.common.models}.
 */

package com.github.ojilon.cooda.common.models;

import java.io.File;

/**
 * @author Etido Peter
 */
public class ProjectEvent extends BaseEvent<File> {

    /**
     * Constructor for Event.
     *
     * @param content The content of the event.
     */
    public ProjectEvent(File content) {
        super(content);
    }

    /**
     * @return project directory
     */
    public File getFile() {
        return peekContent();
    }
}
