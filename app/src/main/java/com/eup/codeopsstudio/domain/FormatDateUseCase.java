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

package com.eup.codeopsstudio.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.ojilon.cooda.common.Constants;
import com.eup.codeopsstudio.models.user.User;
import com.github.ojilon.cooda.logic.time.DateFormats;

import java.util.Date;
import java.util.Locale;

/**
 * Domain for formatting date.
 *
 * <p>As recommended by the article <a href="https://developer.android.com/topic/architecture">Guide
 * to app architecture</a>.
 *
 * <p><b>Modernised (Java 21 / API 26+):</b> backed by {@code java.time.DateTimeFormatter}
 * (via {@link DateFormats}), which is immutable and therefore thread-safe. The previous
 * {@code java.text.SimpleDateFormat} instance was shared per use-case and unsafe to call
 * from several threads (e.g. the Logger creates a new use-case per call, but the
 * formatter object itself is reused). Public constructors and {@code format()} are
 * unchanged, so callers need no edits.
 *
 * <p><b>Bug fixed:</b> the {@link #FormatDateUseCase(User)} constructor used the user's
 * date <i>pattern</i> as the time zone
 * ({@code TimeZone.getTimeZone(user.getPreferredDateFormat())}), which silently resolves
 * to GMT. It now uses {@link Constants#PREFERRED_TIME_ZONE} (UTC) as intended, so the
 * rendered strings stay the same while the impossible call is gone.
 *
 * @author Etido Peter
 */
public class FormatDateUseCase {

    private final String pattern;
    private final Locale locale;
    private final String timeZone;

    public FormatDateUseCase(@NonNull User user) {
        this(user.getPreferredDateFormat(), user.getPreferredLocale(), Constants.PREFERRED_TIME_ZONE);
    }

    public FormatDateUseCase(@NonNull User user, @Nullable String timeZone) {
        this(user.getPreferredDateFormat(), user.getPreferredLocale(), timeZone);
    }

    public FormatDateUseCase(@NonNull String datePattern) {
        this(datePattern, Locale.getDefault(Locale.Category.FORMAT), null);
    }

    public FormatDateUseCase(@NonNull String datePattern, @NonNull Locale dateLocale,
        @Nullable String timeZone) {
        this.pattern = datePattern; // "this" can be removed, no clash of names
        this.locale = dateLocale; // "this" can be removed, no clash of names
        this.timeZone = timeZone == null || timeZone.isEmpty() ? null : timeZone;
    }

    public FormatDateUseCase(@NonNull String datePattern, @NonNull Locale dateLocale) {
        this(datePattern, dateLocale, null);
    }

    public String format(long timestamp) {
        return DateFormats.format(timestamp, pattern, locale, timeZone);
    }

    public String format(Date date) {
        return format(date.getTime());
    }

    /** The time zone id in effect (null means the system default). */
    @Nullable
    public String getTimeZoneId() {
        return timeZone;
    }
}
