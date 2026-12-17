/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure java.time date formatting, replacing the stateless parts of
 * {@code FormatDateUseCase}.
 *
 * <p><b>Why java.time:</b> minSdk is 26, and {@code java.time} became part of
 * the Android platform in API 26. The old {@code SimpleDateFormat} code was
 * not thread-safe and was constructed on every log line. {@code DateTimeFormatter}
 * is immutable and thread-safe.
 *
 * <p><b>Bug fixed:</b> {@code FormatDateUseCase(User)} used the user's date
 * *pattern* as the time zone when no explicit zone was given
 * ({@code TimeZone.getTimeZone(user.getPreferredDateFormat())}), which
 * silently fell back to GMT. Here pattern, locale and zone are independent
 * parameters.
 */
package com.github.ojilon.cooda.logic.time;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class DateFormats {

    /** Zone used when an explicit zone id cannot be understood. */
    public static final String FALLBACK_ZONE = "UTC";

    private DateFormats() {
    }

    /**
     * Formats epoch milliseconds using the pattern/locale/zone.
     * A null/blank zone means the system default zone, matching
     * {@code new SimpleDateFormat(pattern, locale)} without
     * {@code setTimeZone(...)} — this is what the old
     * {@code FormatDateUseCase(String)} did.
     */
    public static String format(long epochMillis, String pattern, Locale locale, String zoneId) {
        DateTimeFormatter formatter = formatter(pattern, locale, zoneId);
        return formatter.format(Instant.ofEpochMilli(epochMillis));
    }

    /** Builds a formatter; null locale → default format locale; null/blank zone → system default. */
    public static DateTimeFormatter formatter(String pattern, Locale locale, String zoneId) {
        Locale effectiveLocale = locale == null ? Locale.getDefault(Locale.Category.FORMAT) : locale;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, effectiveLocale);
        return formatter.withZone(resolveZone(zoneId));
    }

    /**
     * Resolves a zone id. Null/blank → {@link ZoneId#systemDefault()};
     * an unknown id → UTC (the old code called {@code TimeZone.getTimeZone(id)}
     * which silently produced GMT for garbage, e.g. a date pattern passed by mistake).
     */
    public static ZoneId resolveZone(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(zoneId.trim());
        } catch (RuntimeException e) {
            return ZoneId.of(FALLBACK_ZONE);
        }
    }
}
