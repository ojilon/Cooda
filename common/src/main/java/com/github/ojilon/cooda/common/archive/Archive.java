/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Archive interface defining the contract for archive operations.
 *
 * <p>Pure logic interface. The {@code OnArchiveListener} callback pattern is
 * a candidate for reimplementation in Odin using procedural callbacks.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common.archive}
 * to {@code com.github.ojilon.cooda.common.archive}.
 */

package com.github.ojilon.cooda.common.archive;

import androidx.annotation.NonNull;

/**
 * @author Etido Peter
 */
public interface Archive {
    @NonNull
    String getType();

    interface OnArchiveListener {
        void onComplete(String message);

        void onError(Exception exception);

        void onFileProgress(long bytesWritten, long totalBytes, String fileName);

        void onInitialize(String message);

        void onSpeedUpdate(String message);

        void onStart(int totalItems);

        void onUpdateProgress(int progress, int total, String currentFile, int itemsLeft);
    }

    class NoOPListener implements OnArchiveListener {

        public NoOPListener() {
            // Default
        }

        @Override
        public void onInitialize(String message) {
            // No-op
        }

        @Override
        public void onStart(int totalItems) {
            // No-op
        }

        @Override
        public void onUpdateProgress(int progress, int total, String currentFile, int itemsLeft) {
            // No-op
        }

        @Override
        public void onFileProgress(long bytesWritten, long totalBytes, String fileName) {
            // No-op
        }

        @Override
        public void onComplete(String message) {
            // No-op
        }

        @Override
        public void onError(Exception exception) {
            // No-op
        }

        @Override
        public void onSpeedUpdate(String message) {
            // No-op
        }
    }
}
