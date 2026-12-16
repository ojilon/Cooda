/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Pure semantic-version ordering, extracted from
 * {@code com.eup.codeopsstudio.util.versioning.VersionComparator} and
 * {@code ReleaseType}.
 *
 * <p>No Android types: runs on any JVM. Behaviour matches the original:
 * <ul>
 *   <li>normalise: trim, lower-case, spaces become '-';</li>
 *   <li>split "core-label" on the first '-';</li>
 *   <li>compare dot-separated numeric core parts (missing parts are 0,
 *       non-numeric parts count as 0);</li>
 *   <li>compare labels by stage priority: alpha &lt; beta &lt; rc &lt; pr &lt; stable,
 *       an empty label means stable, a label is matched by prefix
 *       ("alphabet" → alpha), unknown labels fall back to stable.</li>
 * </ul>
 */
package com.github.ojilon.cooda.logic.versioning;

import java.util.Comparator;
import java.util.Locale;

public final class VersionOrder implements Comparator<String> {

    /** Shared stateless instance. */
    public static final VersionOrder INSTANCE = new VersionOrder();

    private VersionOrder() {
    }

    @Override
    public int compare(String v1, String v2) {
        String a = normalize(v1);
        String b = normalize(v2);

        String[] p1 = a.split("-", 2);
        String[] p2 = b.split("-", 2);

        int core = compareCore(p1[0], p2[0]);
        if (core != 0) {
            return core;
        }
        String l1 = p1.length > 1 ? p1[1] : "";
        String l2 = p2.length > 1 ? p2[1] : "";
        return compareLabel(l1, l2);
    }

    /**
     * Pre-release stage, ordered {@code ALPHA < BETA < RELEASE_CANDIDATE < PRE_RELEASE < STABLE}.
     * (Moved from {@code util.versioning.ReleaseType}; names and priorities unchanged.)
     */
    public enum ReleaseStage {
        ALPHA(1, "alpha"),
        BETA(2, "beta"),
        RELEASE_CANDIDATE(3, "rc"),
        PRE_RELEASE(4, "pr"),
        STABLE(5, "stable");

        private final int priority;
        private final String key;

        ReleaseStage(int priority, String key) {
            this.priority = priority;
            this.key = key;
        }

        public int priority() {
            return priority;
        }

        public String key() {
            return key;
        }

        @Override
        public String toString() {
            return key;
        }

        /** Lookup by enum-style name (case-insensitive); unknown/empty → ALPHA. */
        public static ReleaseStage fromName(String name) {
            if (name == null || name.isEmpty()) {
                return ALPHA;
            }
            for (ReleaseStage stage : values()) {
                if (stage.name().equalsIgnoreCase(name)) {
                    return stage;
                }
            }
            return ALPHA;
        }

        /** Lookup by version label prefix (e.g. "beta2" → BETA); empty/unknown → STABLE. */
        public static ReleaseStage fromLabel(String label) {
            if (label == null || label.isEmpty()) {
                return STABLE;
            }
            String lower = label.toLowerCase(Locale.ROOT);
            for (ReleaseStage stage : values()) {
                if (lower.startsWith(stage.key)) {
                    return stage;
                }
            }
            return STABLE;
        }
    }

    private static String normalize(String v) {
        return v == null ? "" : v.trim().toLowerCase(Locale.ROOT).replace(" ", "-");
    }

    private static int compareCore(String c1, String c2) {
        String[] a1 = c1.split("\\.");
        String[] a2 = c2.split("\\.");
        int max = Math.max(a1.length, a2.length);
        for (int i = 0; i < max; i++) {
            int x = i < a1.length ? parseInt(a1[i]) : 0;
            int y = i < a2.length ? parseInt(a2[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int compareLabel(String l1, String l2) {
        ReleaseStage r1 = ReleaseStage.fromLabel(l1);
        ReleaseStage r2 = ReleaseStage.fromLabel(l2);
        return Integer.compare(r1.priority(), r2.priority());
    }
}
