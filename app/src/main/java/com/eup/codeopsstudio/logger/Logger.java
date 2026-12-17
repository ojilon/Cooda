/*
 * This file is part of CodeOps Studio.
 * CodeOps Studio - Code anywhere anytime
 * https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see https://www.gnu.org/licenses/
 *
 * If you have more questions, feel free to message Etido Peter if you have any
 * questions or need additional information. Email: euptron@gmail.com
 */

package com.eup.codeopsstudio.logger;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.eup.codeopsstudio.logger.model.LogModel;
import com.eup.codeopsstudio.viewmodel.MainViewModel;
import com.github.ojilon.cooda.common.Constants;
import com.github.ojilon.cooda.common.ILog;
import com.github.ojilon.cooda.logic.logging.StackTraces;
import com.github.ojilon.cooda.logic.time.DateFormats;

import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * UI-facing logger: writes to {@link MainViewModel}'s IDE/BUILD log lists (rendered by
 * {@code LogAdapter}) and forwards to {@link ILog} for logcat + file logging.
 *
 * <h2>What changed (logging redesign)</h2>
 * <ul>
 *   <li><b>Stack traces are visible in the IDE log panel.</b> {@link #e(String, String, Throwable)}
 *       used to format only {@code message}, so the throwable vanished from the UI. The message
 *       now keeps the full trace (cause chain, common frames removed).</li>
 *   <li><b>Origin is shown.</b> Every entry appends the first caller outside the logging classes
 *       in the form {@code (at File.java:line)} — so you can see exactly where a log came from,
 *       including the exact line in release builds (ProGuard keeps {@code SourceFile, LineNumberTable}).</li>
 *   <li><b>Cheap timestamps.</b> {@link #getTime()} now uses a static {@code DateTimeFormatter}
 *       instead of building a {@link com.eup.codeopsstudio.models.user.User} (and a
 *       {@code SimpleDateFormat}) on every log call.</li>
 * </ul>
 */
public class Logger {

  private static final String TAG = Logger.class.getSimpleName();
  private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b\\d+\\b");

  private final LogClass logClass;
  private boolean isAttached;
  private MainViewModel model;

  public Logger(@NonNull LogClass logClass) {
    this.logClass = logClass;
  }

  public void attach(@NonNull ViewModelStoreOwner owner) {
    model = new ViewModelProvider(owner).get(MainViewModel.class);
    isAttached = true;
  }

  public void postLog(@NonNull String message) {
    if (!isAttached) return;
    add(new LogModel(highlightNumbers(message)));
  }

  public void d(String tag, String message) {
    if (!isAttached) return;
    ILog.debug(tag, message);
    add(
        new LogModel(
            formatDate(),
            tag,
            getLogLevel(LogLevel.DEBUG),
            highlightNumbers(withOrigin(message))));
  }

  public void d(@NonNull String message) {
    if (!isAttached) return;
    ILog.debug(TAG, message);
    add(new LogModel(highlightNumbers(withOrigin(message))));
  }

  public void e(String tag, String message) {
    e(tag, message, null);
  }

  public void e(String tag, String message, Throwable throwable) {
    if (!isAttached) return;

    if (throwable == null) {
      ILog.error(tag, message);
    } else {
      ILog.error(tag, message, throwable);
    }
    add(
        new LogModel(
            formatDate(),
            tag,
            highlightSpan(getLogLevel(LogLevel.ERROR), 0xffff0000),
            formatError(message, throwable)));
  }

  public void i(String tag, String message) {
    if (!isAttached) return;
    ILog.info(tag, message);
    add(
        new LogModel(
            formatDate(),
            tag,
            highlightSpan(getLogLevel(LogLevel.INFO), 0xFF0D47A1),
            highlightNumbers(withOrigin(message))));
  }

  public void w(String tag, String message) {
    if (!isAttached) return;
    ILog.warning(tag, message);
    add(
        new LogModel(
            formatDate(), tag, highlightSpan(getLogLevel(LogLevel.WARN), 0xffff7043), withOrigin(message)));
  }

  public String getLogLevel(LogLevel logLevel) {
    return LogLevel.getLevel(logLevel);
  }

  public void clear() {
    if (logClass == LogClass.BUILD) {
      model.getBUILDLogs().setValue(new ArrayList<>());
    } else if (logClass == LogClass.IDE) {
      model.getIDELogs().setValue(new ArrayList<>());
    }
  }

  private void add(@NonNull LogModel log) {
    if (logClass == LogClass.BUILD) {
      ArrayList<LogModel> currentList = model.getBUILDLogs().getValue();
      if (currentList == null) currentList = new ArrayList<>();

      currentList.add(log);
      model.getBUILDLogs().postValue(currentList);
    } else if (logClass == LogClass.IDE) {
      ArrayList<LogModel> currentList = model.getIDELogs().getValue();
      if (currentList == null) currentList = new ArrayList<>();

      currentList.add(log);
      model.getIDELogs().postValue(currentList);
    }
  }

  @NonNull
  private SpannableString formatDate() {
    SpannableString spannableDate = new SpannableString(getTime());
    spannableDate.setSpan(
        new ForegroundColorSpan(0xFF1B5E20),
        0,
        spannableDate.length(),
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return spannableDate;
  }

  @NonNull
  private SpannableString highlightNumbers(String message) {
    SpannableString spannableMessage = new SpannableString(message);
    Matcher matcher = NUMBER_PATTERN.matcher(message);
    while (matcher.find()) {
      spannableMessage.setSpan(
          new ForegroundColorSpan(0xFF00FF00),
          matcher.start(),
          matcher.end(),
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    return spannableMessage;
  }

  @NonNull
  private SpannableString highlightSpan(@NonNull String message, int color) {
    SpannableString spannableMessage = new SpannableString(message);
    spannableMessage.setSpan(
        new ForegroundColorSpan(color), 0, message.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return spannableMessage;
  }

  /**
   * Appends the caller origin: {@code message (at File.java:42)}.
   * {@code StackTraces.callerOrigin()} skips the Logger/ILog frames, so the
   * result points at the line that actually called {@code logger.xxx(...)}.
   */
  @NonNull
  private static String withOrigin(String message) {
    String origin = StackTraces.callerOrigin();
    return message + " (at " + origin + ")";
  }

  /**
   * Formats an error entry for the UI panel: message, origin, then the full
   * stack trace (with the cause chain and redundant frames removed).
   * Indentation keeps the trace readable inside the monospace log list item.
   */
  @NonNull
  private static String formatError(String message, @Nullable Throwable throwable) {
    StringBuilder sb = new StringBuilder(message == null ? "" : message);
    sb.append(" (at ").append(StackTraces.callerOrigin()).append(')');
    if (throwable != null) {
      String trace = StackTraces.fullStackTrace(throwable).trim();
      if (!trace.isEmpty()) {
        sb.append('\n');
        for (String line : trace.split("\\R")) {
          sb.append("    ").append(line).append('\n');
        }
      }
    }
    return sb.toString().trim();
  }

  /** Current time formatted with {@link Constants#IDE_LOGS_DATE_FORMAT} (thread-safe). */
  public static String getTime() {
    return DateFormats.format(
        System.currentTimeMillis(), Constants.IDE_LOGS_DATE_FORMAT, Locale.ROOT, null);
  }

  public enum LogClass {
    BUILD,
    IDE
  }
}
