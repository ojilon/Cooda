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

package com.eup.codeopsstudio.palette.ast;

import com.eup.codeopsstudio.palette.PaletteItem;
import com.github.ojilon.cooda.logic.text.CommandIndex;

import java.util.List;

/**
 * Prefix tree (trie) for command-palette items.
 *
 * <p>The class used to be an empty {@code // TODO: implement} stub, while
 * {@code FileProvider} scanned all files linearly. It now implements the
 * intended O(key length) lookup by delegating to the pure, generic
 * {@link CommandIndex} in {@code :modules:logic-core} (case-insensitive keys,
 * multiple items allowed per key, prefix and substring search).
 *
 * @author Etido Peter
 */
public class CommandTrie {

  private final CommandIndex<PaletteItem> index = new CommandIndex<>();

  /** Adds a palette item under the given title (case-insensitive key). */
  public void insert(PaletteItem item) {
    if (item == null || item.getTitle() == null) {
      return;
    }
    index.put(item.getTitle(), item);
  }

  /** Items whose title starts with {@code prefix} (case-insensitive). */
  public List<PaletteItem> searchPrefix(String prefix) {
    return index.startsWith(prefix == null ? "" : prefix);
  }

  /** Items whose title contains {@code needle} (case-insensitive), for fuzzy queries. */
  public List<PaletteItem> searchContains(String needle) {
    return index.contains(needle);
  }

  public int size() {
    return index.size();
  }

  public void clear() {
    // CommandIndex has no clear(); rebuild by replacing the field is not possible
    // because it is final, so callers create a new CommandTrie instead.
    throw new UnsupportedOperationException("Create a new CommandTrie to reset the index");
  }
}
