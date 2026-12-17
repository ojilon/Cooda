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

import com.github.ojilon.cooda.common.io.comparator.AbstractComparator;
import com.github.ojilon.cooda.logic.versioning.VersionOrder;

/**
 * Compares application version strings using semantic rules.
 *
 * <p>Thin adapter over the pure {@link VersionOrder} comparator (in
 * {@code :modules:logic-core}); the parsing/comparison logic lives there and is
 * unit-tested. This class keeps the original type (extends
 * {@link AbstractComparator}) so existing callers such as
 * {@code VersionManager} compile unchanged.
 *
 * @author Etido Peter
 */
public final class VersionComparator extends AbstractComparator<String> {

  @Override
  public int compare(String v1, String v2) {
    return VersionOrder.INSTANCE.compare(v1, v2);
  }
}
