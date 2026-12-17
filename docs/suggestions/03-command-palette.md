# 03 — Command palette: real providers instead of seeded dummy data

## What exists today

| File | State |
| --- | --- |
| `palette/registry/PaletteRegistry.java` | Longest-prefix trigger dispatch. Works. |
| `palette/providers/CommandProvider.java` | Interface: `getTrigger()`, `getItems(rawQuery, contentQuery)`, default `toast()`. |
| `palette/providers/FileProvider.java` | **Seeded with 12 dummy files**; uses `CommandTrie` since this branch. |
| `palette/providers/ActionProvider.java` | Seeded with 3 commands whose actions only `toast("…")`. |
| `palette/providers/RecentProvider.java` | 2 seeded entries, also `toast` only. |
| `palette/providers/HelpProvider.java` | Static help entries (uses `R.string.*`). |
| `palette/providers/LineProvider.java` | **Real** (`:15` jumps to line). Keep as the reference implementation. |
| `palette/providers/SyntaxProvider.java` | **Real** (assets `textmate` scope map). Keep. |
| `palette/providers/SymbolProvider.java` | Half real: parses `@plugins` + `>` commands, then `toast("Executing JGit…")` with `// TODO: call GitManager here`. |
| `palette/providers/WindowProvider.java` | **Real** (window actions). |
| `palette/ast/CommandTrie.java` | Implemented over `logic.text.CommandIndex` on this branch (previously an empty stub). |
| `palette/PaletteItem.java` | `id/title/subtitle/tag/shortcut/action`, `TYPE_HEADER`/`TYPE_COMMAND`. |

`PaletteRegistry` sorts providers by trigger length and picks the longest
prefix match; `""` (FileProvider) is the fallback. `CommandPaletteDialog`
runs `item.getAction()` on click.

---

## 1. `FileProvider` — replace the seed list with the project tree

Current seed (§`seedFiles()`) is `// Exact copy of your dummy files`. The
provider only receives a `Context`, so it needs a source of files. The app has
`FileManager` / `FileUtil` and the open project path lives in
`PreferencesUtils` / `MainViewModel`. Proposed minimal fix: accept an optional
project root and, when it is set, walk it lazily (capped), keeping the seed
list only as a preview when no project is open.

```java
package com.eup.codeopsstudio.palette.providers;

import android.content.Context;
import androidx.annotation.Nullable;
import com.eup.codeopsstudio.palette.PaletteItem;
import com.eup.codeopsstudio.palette.ast.CommandTrie;
import com.github.ojilon.cooda.logic.text.FileNames;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FileProvider implements CommandProvider {

  private static final int MAX_FILES = 2000;

  private final Context context;
  private final CommandTrie trie = new CommandTrie();
  private final List<PaletteItem> allFiles = new ArrayList<>();

  public FileProvider(Context context) {
    this(context, null);
  }

  /** @param projectRoot project directory to index, or null for the preview list */
  public FileProvider(Context context, @Nullable File projectRoot) {
    this.context = context;
    if (projectRoot != null && projectRoot.isDirectory()) {
      index(projectRoot, projectRoot.getAbsolutePath().length() + 1);
    }
    if (allFiles.isEmpty()) {
      seedPreview();
    }
    for (PaletteItem item : allFiles) {
      trie.insert(item);
    }
  }

  private void index(File dir, int rootPrefix) {
    File[] children = dir.listFiles();
    if (children == null) {
      return;
    }
    for (File child : children) {
      if (allFiles.size() >= MAX_FILES) {
        return;
      }
      String name = child.getName();
      if (name.startsWith(".")) {
        continue; // skip .git, .idea, .gradle …
      }
      if (child.isDirectory()) {
        index(child, rootPrefix);
        continue;
      }
      String relative = child.getAbsolutePath().substring(rootPrefix);
      PaletteItem item = new PaletteItem(
          "file:" + relative,
          name,
          relative,
          FileNames.extensionLower(name),
          () -> openFile(child));
      allFiles.add(item);
    }
  }

  private void openFile(File file) {
    // Wire to the same action used by the tree view (e.g. FileManager / event bus).
    toast("Open " + file.getName());
  }

  private void seedPreview() {
    // Keep a handful of entries so an empty palette still shows the section.
    allFiles.add(new PaletteItem("file:MainActivity.java", "MainActivity.java",
        "app/src/main", "File", () -> toast("Open Main")));
  }

  @Override
  public String getTrigger() {
    return "";
  }

  @Override
  public List<PaletteItem> getItems(String rawQuery, String contentQuery) {
    List<PaletteItem> results = new ArrayList<>();
    results.add(new PaletteItem("Files"));
    String search = contentQuery == null ? "" : contentQuery.toLowerCase();
    if (search.isEmpty()) {
      results.addAll(allFiles);
      return results;
    }
    for (PaletteItem item : trie.searchPrefix(search)) {
      if (!results.contains(item)) results.add(item);
    }
    for (PaletteItem item : trie.searchContains(search)) {
      if (!results.contains(item)) results.add(item);
    }
    return results;
  }
}
```

`PaletteRegistry` passes the project root; `getCodeEditorPane()` in the dialog
already knows the current project (the registry constructor takes `Context`):

```java
// PaletteRegistry constructor
File projectRoot = /* current project dir, e.g. from MainViewModel/PreferencesUtils */ null;
providers.add(new FileProvider(context, projectRoot));
```

**Expected layout impact:** indexing runs on the UI thread in the constructor;
if projects are large, move `index(...)` into a background `ExecutorService`
and `trie.insert` results into the main thread, or expose an
`updateIndex(List<File>)` method called from the file watcher
(`FileWatcherService` already reports changes).

---

## 2. `ActionProvider` — wire the three commands to real code

Today: `toast("Wrap Toggled")`, `toast("Theme")`, `toast("Formatted")`.
They map to features that already exist elsewhere in the app; point the
`Runnable`s at them rather than inventing new systems:

| Command | Existing code to call |
| --- | --- |
| Toggle Word Wrap | `codeEditorPane.getEditor().setWordWrap(...)` / the editor preference toggled in settings (`PreferencesUtils`) |
| Change Color Theme | `ThemeManager.applyTheme()` flow from `ui/settings/ThemeFragment` (`PreferencesUtils.getCurrentTheme`) |
| Format Document | the formatter action used by the editor toolbar (`CodeEditorPane` / `TextActionWindow`) |

Suggested shape: `ActionProvider` gets the `CodeEditorPane` like
`SyntaxProvider` does:

```java
public class ActionProvider implements CommandProvider {
  private final Context context;
  private final CodeEditorPane codeEditorPane;
  private final List<PaletteItem> globalCommands = new ArrayList<>();

  public ActionProvider(Context context, CodeEditorPane codeEditorPane) {
    this.context = context;
    this.codeEditorPane = codeEditorPane;
    seedCommands();
  }

  private void seedCommands() {
    globalCommands.add(new PaletteItem(
        "cmd_wrap", context.getString(R.string.word_wrap), "View", "Cmd",
        () -> {
          if (codeEditorPane == null) return;
          boolean wrap = !PreferencesUtils.isWordWrapEnabled(); // add getter if missing
          PreferencesUtils.setWordWrapEnabled(wrap);
          codeEditorPane.getEditor().setWordWrap(wrap);
        }));

    globalCommands.add(new PaletteItem(
        "cmd_theme", context.getString(R.string.change_theme), "Preferences", "Cmd",
        () -> {
          // Same entry point as the settings screen's theme picker.
          context.startActivity(new Intent(context, com.eup.codeopsstudio.ui.settings.ThemeFragment.class));
        }));

    globalCommands.add(new PaletteItem(
        "cmd_format", context.getString(R.string.format_document), "Formatter", "Cmd",
        () -> {
          if (codeEditorPane != null) codeEditorPane.formatDocument(); // add if missing
        }));
  }
}
```

Then in `PaletteRegistry`:

```java
providers.add(new ActionProvider(context, cep));
```

> Verify the exact method names (`setWordWrap`, `formatDocument`,
> `ThemeFragment`) in the editor/settings sources before applying; if a
> method does not exist, add a thin method on `CodeEditorPane` that calls the
> same code the toolbar button uses, so the palette and the toolbar cannot
> drift.

---

## 3. `SymbolProvider` — implement the Git commands with the app's JGit wrapper

`handleGitPlugin` currently prints `toast("Executing JGit: " + gitCmd)` and
leaves `// TODO: call GitManager here` / `// TODO: Show available Git options`.
The app already depends on JGit (`GitUI`, `git/` package). The minimum useful
version: parse the sub-command and call an existing helper, running off the
main thread (JGit is blocking), reporting errors through the palette:

```java
private void runGitCommand(String gitArgs) {
  // JGit calls block; keep the palette responsive.
  java.util.concurrent.CompletableFuture.runAsync(() -> {
    try {
      // Replace with the project's Git wrapper (e.g. GitManager.open(repoDir).exec(gitArgs)).
      com.eup.codeopsstudio.git.GitUI.runCommand(gitArgs); // adapt to the real API
    } catch (Exception e) {
      ILog.error("SymbolProvider", "git " + gitArgs + " failed", e);
      toast("git failed: " + e.getMessage());
    }
  });
}
```

If `GitUI` is an Activity with static-only helpers, extract the pure JGit
`Git` call into a small `git/GitCommandRunner.java` in the app module (no
Android types) so both `GitUI` and the palette can call it. That runner is
also a good candidate for `logic-core` tests later (JGit is a pure-JVM
dependency).

For `handleJavaPlugin` (`Javac: Compile`, `Java: Run`), the app has build
services (`BackgroundMessagingService` / `OutPutFragment` build log). Route
the action to the existing build entry point, not a toast.

---

## 4. `RecentProvider` — persist recently used commands

Today it returns two hard-coded items. The palette dialog already knows the
chosen `PaletteItem` id (`item.getId()` is available via the getter; add one
if missing). Suggested:

- Store last N ids in `SharedPreferences` (through `PreferencesUtils`) when an
  item is executed (`CommandPaletteDialog` click listener).
- `RecentProvider` keeps a `Map<String, PaletteItem> known` updated by the
  registry each time a provider returns items, and returns items for the
  stored ids (skipping ids that are no longer produced).

Sketch (registry side):

```java
// PaletteRegistry
private final Map<String, PaletteItem> knownItems = new HashMap<>();

public List<PaletteItem> search(String query) {
    List<PaletteItem> items = ...; // existing dispatch
    for (PaletteItem item : items) {
        if (item.getType() == PaletteItem.TYPE_COMMAND) {
            knownItems.put(item.getId(), item);
        }
    }
    return items;
}

public void recordSelection(PaletteItem item) {
    if (item != null && item.getType() == PaletteItem.TYPE_COMMAND) {
        recentProvider.record(item.getId());
    }
}

public List<PaletteItem> recent() {
    return recentProvider.getItems("", "", knownItems);
}
```

Note: `PaletteItem` currently has `getId()`? Check — the constructors take an
`id`; if there is no getter, add:

```java
public String getId() {
    return id;
}
```

`PaletteItem.equals` compares id/title/subtitle/tag, which is fine for the
`AsyncListDiffer`.

---

## 5. Shared matching helper for text providers

`FileProvider`, `ActionProvider`, `SyntaxProvider` each do
`.toLowerCase().contains(search)`. `logic-core` has `Slice.collapseWhitespace`
and `FileNames.isBlank`; for matching, a small shared helper avoids the
repeated `boolean matchesTitle … matchesSubtitle …` blocks:

```java
// palette/providers/ProviderSearch.java  (new file, suggested)
package com.eup.codeopsstudio.palette.providers;

import com.eup.codeopsstudio.palette.PaletteItem;
import java.util.List;

public final class ProviderSearch {
  private ProviderSearch() {}

  public static boolean matches(PaletteItem item, String query) {
    if (query == null || query.isEmpty()) return true;
    String q = query.toLowerCase(java.util.Locale.ROOT);
    return contains(item.getTitle(), q) || contains(item.getSubtitle(), q)
        || contains(item.getTag(), q);
  }

  private static boolean contains(String value, String q) {
    return value != null && value.toLowerCase(java.util.Locale.ROOT).contains(q);
  }

  public static void addIfMatches(List<PaletteItem> out, List<PaletteItem> source, String query) {
    for (PaletteItem item : source) {
      if (matches(item, query)) out.add(item);
    }
  }
}
```

(For performance on big lists, build a `List<Pair<String,String>>` of folded
search keys once per provider instead of folding per keystroke; optional.)

---

## 6. `PaletteRegistry` — testability

The registry currently constructs all providers in its constructor with
Android `Context`/`EditText` arguments, so it cannot be unit-tested on the
JVM. A small refactor makes the dispatch logic pure and testable with
`logic-core` tests:

```java
// palette/registry/PaletteRouter.java — pure dispatch (new file, suggested)
package com.eup.codeopsstudio.palette.registry;

import com.eup.codeopsstudio.palette.PaletteItem;
import com.eup.codeopsstudio.palette.providers.CommandProvider;
import java.util.ArrayList;
import java.util.List;

public final class PaletteRouter {
  private final List<CommandProvider> providers;

  public PaletteRouter(List<CommandProvider> providers) {
    this.providers = new ArrayList<>(providers);
    providers.sort((a, b) -> Integer.compare(b.getTrigger().length(), a.getTrigger().length()));
  }

  public CommandProvider providerFor(String query) {
    if (query == null || query.isEmpty()) return null;
    int maxLen = -1;
    CommandProvider best = null;
    for (CommandProvider p : providers) {
      String t = p.getTrigger();
      if (query.startsWith(t) && t.length() > maxLen) {
        maxLen = t.length();
        best = p;
      }
    }
    return best;
  }

  public List<PaletteItem> search(String query) {
    CommandProvider p = providerFor(query);
    if (p == null) return new ArrayList<>();
    return p.getItems(query, query.substring(p.getTrigger().length()));
  }
}
```

`PaletteRegistry` keeps ownership of the Android-constructed providers and
delegates `search` to `PaletteRouter`. A JUnit test can then use fake
`CommandProvider`s (listed in `docs/suggestions/04-testing-strategy.md`).

---

## 7. Checklist

- [ ] `FileProvider`: project-root index (background if large), drop dummy list
- [ ] `ActionProvider`: wire to editor/settings code paths; add `CodeEditorPane` param
- [ ] `SymbolProvider`: JGit runner extracted, real Git sub-commands; Java plugin actions to build service
- [ ] `RecentProvider`: persist ids, `PaletteRegistry.recordSelection`
- [ ] `PaletteItem.getId()` getter (if missing)
- [ ] `ProviderSearch` helper; use in File/Action/Syntax providers
- [ ] `PaletteRouter` pure dispatch + tests
