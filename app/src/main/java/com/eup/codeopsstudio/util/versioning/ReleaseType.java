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

package com.eup.codeopsstudio.util.versioning;

import com.github.ojilon.cooda.logic.versioning.VersionOrder.ReleaseStage;

/**
 * Defines the release types used by the app when comparing versions.
 *
 * <p>Defines ordering: ALPHA &lt; BETA &lt; RC &lt; PR &lt; STABLE.
 *
 * <p>Thin adapter over {@link ReleaseStage} (pure enum in
 * {@code :modules:logic-core}); the table and lookup rules live there and are
 * unit-tested. Existing call sites keep working unchanged.
 *
 * @author Etido Peter
 */
public enum ReleaseType {

  /** Early development build. */
  ALPHA(ReleaseStage.ALPHA),
  /** Limited testing build. */
  BETA(ReleaseStage.BETA),
  /** Near-final build. */
  RELEASE_CANDIDATE(ReleaseStage.RELEASE_CANDIDATE),
  /** Pre-release build. */
  PRE_RELEASE(ReleaseStage.PRE_RELEASE),
  /** Official public build. */
  STABLE(ReleaseStage.STABLE);

  private final ReleaseStage stage;

  ReleaseType(ReleaseStage stage) {
    this.stage = stage;
  }

  public int getPriority() {
    return stage.priority();
  }

  public String getKey() {
    return stage.key();
  }

  @Override
  public String toString() {
    return stage.key();
  }

  /** Lookup by enum-style name (case-insensitive); empty/unknown → ALPHA. */
  public static ReleaseType fromName(String name) {
    return fromStage(ReleaseStage.fromName(name));
  }

  /** Lookup by version label prefix (e.g. "beta2" → BETA); empty/unknown → STABLE. */
  public static ReleaseType fromLabel(String label) {
    return fromStage(ReleaseStage.fromLabel(label));
  }

  private static ReleaseType fromStage(ReleaseStage stage) {
    for (ReleaseType type : values()) {
      if (type.stage == stage) {
        return type;
      }
    }
    return ALPHA;
  }
}
