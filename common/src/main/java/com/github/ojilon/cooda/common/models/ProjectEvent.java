/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Project event carrying a {@link MetaDocument} as its payload. File-backed projects and
 * SAF tree projects are both supported.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.models}
 * to {@code com.github.ojilon.cooda.common.models}.
 */

package com.github.ojilon.cooda.common.models;

import java.io.File;

/**
 * @author Etido Peter
 */
public class ProjectEvent extends BaseEvent<MetaDocument> {

    /**
     * Constructor for Event.
     *
     * @param content The content of the event.
     */
    public ProjectEvent(MetaDocument content) {
        super(content);
    }

    /**
     * Convenience constructor for file-backed projects.
     */
    public ProjectEvent(File content) {
        super(content != null ? new MetaDocument(content) : null);
    }

    /**
     * @return project document, or null when the project was closed
     */
    public MetaDocument getDocument() {
        return peekContent();
    }

    /**
     * @return project directory as a File, or null for SAF-backed projects
     */
    public File getFile() {
        MetaDocument document = peekContent();
        return document != null ? document.toFile() : null;
    }
}
