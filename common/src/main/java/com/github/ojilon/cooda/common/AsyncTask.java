/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * Asynchronous task executor optimized for Android.
 *
 * <p>Package renamed from {@code com.eup.codeopsstudio.common}
 * to {@code com.github.ojilon.cooda.common}.
 */

package com.github.ojilon.cooda.common;

import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Asynchronous task executor optimized for Android. This class provides a comprehensive set of
 * utilities for executing asynchronous tasks, handling callbacks, and managing UI thread
 * interactions.
 *
 * <p>The AsyncTask class leverages CompletableFuture and a custom MainThreadExecutor to ensure
 * efficient and non-blocking execution of tasks while maintaining smooth interaction with the user
 * interface.
 *
 * @author Etido Peter
 * @version 1.1
 * @since 2024-04-22
 */
public class AsyncTask {

    public static final String LOG_TAG = AsyncTask.class.getSimpleName();
    private static final int CPU_PROCESSORS_COUNT = Runtime.getRuntime().availableProcessors();
    public static final Executor executor = Executors.newFixedThreadPool(CPU_PROCESSORS_COUNT);

    /**
     * Cancels a scheduled runnable by removing it from the UI thread's message queue.
     *
     * @param action The runnable to cancel.
     */
    public static void cancelRunLater(Runnable action) {
        if (action == null) return;
        MainThreadExecutor.getInstance().cancelExecute(action);
    }

    /**
     * Executes a callable task asynchronously and invokes the provided callback upon completion.
     * Supports posting callback after the specified delay.
     *
     * @param callable      The callable task to execute.
     * @param callback      The callback to invoke upon task completion.
     * @param delayDuration The delay (in seconds) before executing the task. If zero or negative,
     *                      executes immediately.
     * @param <R>           The type of result returned by the task.
     */
    @RequiresApi(api = Build.VERSION_CODES.S)
    public static <R> void execute(Callable<R> callable, CallbackWithError<R> callback,
        long delayDuration) {
        execute(callable, callback, delayDuration, TimeUnit.SECONDS);
    }

    /**
     * Executes a callable task asynchronously and invokes the provided callback upon completion.
     * Supports posting callback after the specified delay.
     *
     * @param callable   The callable task to execute.
     * @param callback   The callback to invoke upon task completion.
     * @param delayMills The delay before executing the task. If zero or negative, executes
     *                   immediately.
     * @param timeUnit   the time unit type for delay period
     * @param <R>        The type of result returned by the task.
     */
    @RequiresApi(api = Build.VERSION_CODES.S)
    public static <R> void execute(Callable<R> callable, @NonNull CallbackWithError<R> callback,
        long delayMills, TimeUnit timeUnit) {
        runProvideError(callable).whenCompleteAsync(callback::onComplete,
            CompletableFuture.delayedExecutor(delayMills, timeUnit));
    }

    /**
     * Executes a task and invokes the callback on resolution thread
     *
     * @see #runNonCancelable(Callable, CallbackWithError) for main thread callback invocation
     */
    public static <R> void execute(Callable<R> callable,
        @NonNull CallbackWithError<R> callbackWithError) {
        runProvideError(callable).whenComplete(callbackWithError::onComplete);
    }

    /**
     * Executes a callable task asynchronously and returns a CompletableFuture. Throws a
     * CompletionException if an exception occurs during execution.
     *
     * @param callable The callable task to execute.
     * @param <R>      The type of result returned by the task.
     * @return A CompletableFuture representing the result of the task.
     */
    public static <R> CompletableFuture<R> runProvideError(Callable<R> callable) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return callable.call();
            } catch (Throwable throwable) {
                throw new CompletionException(throwable);
            }
        });
    }

    /**
     * Posts the runnable into the UI thread to be run later after the specified amount of time
     * elapses.
     *
     * @param runnable The Runnable that will be executed.
     * @param delay    The delay (in milliseconds) until the Runnable will be executed.
     */
    public static void runLaterOnUiThread(Runnable runnable, long delay) {
        MainThreadExecutor.getInstance().executeAfterDelay(runnable, delay);
    }

    /**
     * Executes a callable task asynchronously and invokes the provided callback on the main UI
     * thread upon completion.
     */
    public static <R> void runNonCancelable(Callable<R> callable,
        @NonNull CallbackWithError<R> callbackWithError) {
        runProvideError(callable).whenCompleteAsync(callbackWithError::onComplete,
            MainThreadExecutor.getInstance());
    }

    /**
     * Executes a callable task asynchronously and invokes the provided callback on the main UI
     * thread upon completion. Handles task completion without error.
     */
    public static <R> void runNonCancelable(Callable<R> callable, Callback<R> callback) {
        run(callable).whenCompleteAsync((result, throwable) -> callback.onComplete(result),
            MainThreadExecutor.getInstance());
    }

    /**
     * Executes a callable task asynchronously and returns a CompletableFuture. Returns null to
     * indicate error if an exception occurs during execution.
     *
     * @param callable The callable task to execute.
     * @param <R>      The type of result returned by the task.
     * @return A CompletableFuture representing the result of the task if successful or null in case
     * of an error
     */
    public static <R> CompletableFuture<R> run(Callable<R> callable) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return callable.call();
            } catch (Throwable throwable) {
                return null;
            }
        });
    }

    /**
     * Execute task on background thread
     *
     * @param runnable The runnable to execute
     * @since CodeOps Studio version 1.0.3
     */
    public static void runOnBackgroundThread(Runnable runnable) {
        CompletableFuture.runAsync(runnable);
    }

    /**
     * Posts the runnable into the UI thread to be run later.
     *
     * @param runnable The code to run
     */
    public static void runOnUiThread(Runnable runnable) {
        MainThreadExecutor.getInstance().execute(runnable);
    }

    /**
     * Interface for handling task completion without error.
     *
     * @param <R> The type of result returned by the task.
     */
    public interface Callback<R> {
        void onComplete(R result);
    }

    /**
     * Interface for handling task completion with error.
     *
     * @param <R> The type of result returned by the task.
     */
    public interface CallbackWithError<R> {
        void onComplete(R result, Throwable throwable);
    }

    private static class MainThreadExecutor implements Executor {
        private static MainThreadExecutor mainInstance = null;
        private final Handler mainHandler;

        private MainThreadExecutor() {
            mainHandler = createAsync(Looper.getMainLooper());
        }

        @NonNull
        private static Handler createAsync(Looper looper) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return Handler.createAsync(looper);
            }
            return new Handler(looper);
        }

        @Override
        public void execute(Runnable action) {
            if (isMainThread()) {
                action.run();
            } else {
                mainHandler.post(action);
            }
        }

        public void cancelExecute(Runnable runnable) {
            mainHandler.removeCallbacks(runnable);
        }

        public static void checkMainThread() {
            if (!isMainThread()) {
                throw new IllegalStateException(
                    "Not running on main thread when it is required " + "to.");
            }
        }

        public static boolean isMainThread() {
            return Thread.currentThread() == Looper.getMainLooper().getThread();
        }

        public void executeAfterDelay(final Runnable runnable, long delayMills) {
            mainHandler.postDelayed(runnable, delayMills);
        }

        public static MainThreadExecutor getInstance() {
            if (mainInstance == null) {
                mainInstance = new MainThreadExecutor();
            }
            return mainInstance;
        }
    }
}
