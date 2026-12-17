/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 * The original author (Etido Peter, euptron@gmail.com) is retained in the
 * copyright header above. Contributions after the fork are by ojilon.
 *
 * An ILog.LogListener that writes all received log messages to a file on a
 * background thread. Designed to be fast and non-blocking, safe for debugging
 * freezes: each line is flushed immediately and the queue is unbounded.
 *
 * <p>Note: since the ILog redesign, WARN/ERROR entries are also recorded in
 * release builds (previously the whole logger was silent outside debug).
 * File logging is therefore no longer tied to the debug gate.
 */
package com.github.ojilon.cooda.common;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * An ILog.LogListener that writes all received log messages to a file on a background thread. This
 * is designed to be fast and non-blocking, making it safe to use for debugging freezes.
 *
 * @author Etido Peter
 */
public class FileLogListener implements ILog.LogListener {

  private static final String TAG = "FileLogListener";
  private static final String SHUTDOWN_MARKER = "SHUTDOWN_LOGGER";

  private final BlockingQueue<String> logQueue = new LinkedBlockingQueue<>();
  private final ExecutorService executor = Executors.newSingleThreadExecutor();
  private final File logFile;
  private volatile boolean isRunning = true;

  /**
   * Initializes the logger. It appends a session marker on each app start.
   *
   * @param context App context to resolve file paths.
   * @param fileName The name of the log file to create (e.g., "debug_log.txt").
   */
  public FileLogListener(@NonNull Context context, @NonNull String fileName) {
    // Same location as before: <shared storage>/Documents/<package>/<fileName>.
    // Falls back to the app-private external dir when the public directory cannot be created.
    File storageDir =
        new File(Environment.getExternalStorageDirectory(), Constants.DEBUG_LOGGING_PATH_CUE);
    if (!storageDir.exists() && !storageDir.mkdirs()) {
      File fallback = new File(context.getExternalFilesDir(null), "logs");
      //noinspection ResultOfMethodCallIgnored
      fallback.mkdirs();
      storageDir = fallback;
      Log.w(TAG, "Public log dir unavailable, using " + storageDir.getAbsolutePath());
    }
    this.logFile = new File(storageDir, fileName);
    executor.submit(this::processLogQueue);
    Log.d(TAG, "Log file initialized at: " + logFile.getAbsolutePath());
  }

  @Override
  public void onLog(String formattedMessage) {
    if (isRunning) {
      logQueue.offer(formattedMessage);
    }
  }

  private void processLogQueue() {
    try (BufferedWriter writer = new BufferedWriter(new FileWriter(logFile, /*append=*/ true))) {
      writer.write("--- Log Session Started ---\n\n");
      writer.flush();

      while (isRunning || !logQueue.isEmpty()) {
        String logMessage = logQueue.take();
        if (SHUTDOWN_MARKER.equals(logMessage)) {
          break;
        }
        writer.write(logMessage);
        writer.newLine();
        // Flush every line so a freeze/crash does not lose the tail.
        writer.flush();
      }
    } catch (IOException e) {
      Log.e(TAG, "Error writing to log file", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt(); // Preserve the interrupted status
      Log.e(TAG, "Log processing thread was interrupted.", e);
    }
  }

  /** Flushes the queue and stops the writer thread. */
  public void stop() {
    if (isRunning) {
      isRunning = false;
      logQueue.offer(SHUTDOWN_MARKER);
      executor.shutdown();
    }
  }

  /** The file this listener writes to. */
  @NonNull
  public File getLogFile() {
    return logFile;
  }
}
