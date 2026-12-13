/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Utility to expose the application context within the codebase.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common}
 * to {@code com.github.ojilon.cooda.common}.
 */

package com.github.ojilon.cooda.common;

import android.annotation.SuppressLint;
import android.content.Context;

import androidx.annotation.DimenRes;
import androidx.annotation.NonNull;

/**
 * Utility to expose the application context within the codebase
 *
 * @author Etido Peter
 */
public class ContextManager {

    @SuppressLint("StaticFieldLeak")
    private static Context mContext;

    private ContextManager() {
        // Hide
    }

    public static void initialize(@NonNull Context context) {
        mContext = context.getApplicationContext();
    }

    public int getOriginalDimensionPixelSize(@DimenRes int resId) {
        return getOriginalDimensionPixelSize(mContext, resId);
    }

    public static int getOriginalDimensionPixelSize(@NonNull Context context, @DimenRes int resId) {
        return (int)
            (context.getResources().getDimension(resId)
                / context.getResources().getDisplayMetrics().density);
    }

    public static String getPackageName() {
        return getApplicationContext().getPackageName();
    }

    public static Context getApplicationContext() {
        if (mContext == null) {
            throw new IllegalStateException("initialize() hasn't been called.");
        }
        return mContext;
    }
}
