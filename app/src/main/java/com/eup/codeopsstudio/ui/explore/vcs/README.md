# `ui/explore/vcs/` — Source Control pane (suggested new package)

**Status: proposed — snippets only, nothing compiled, no app code changed.**
Concept image:
[`docs/suggestions/assets/ui-source-control.png`](../../../../../../../../../../docs/suggestions/assets/ui-source-control.png) ·
overview: [`docs/suggestions/08-ui-refresh.md`](../../../../../../../../../../docs/suggestions/08-ui-refresh.md).

`ui/explore/VersionSourceControlFragment.java` is still a stub: it inflates
`fragment_vsc.xml` (a placeholder `TextView` reading *"Version Source
Control!"*) and is reachable from the side rail (`nav_vscFragment`, menu item
`action_source_control`). JGit is imported by exactly six files, all in
`git/` — so this pane keeps that boundary: the fragment only ever sees plain
models, and the JGit calls live behind `GitStatusReader` in `git/`.

| File | Purpose |
| --- | --- |
| `SourceControlFragment.java` | replaces the `fragment_vsc.xml` stub; hosts the rail pane |
| `model/RepoScreenState.java` | immutable snapshot: root, branch, ahead/behind, groups |
| `model/FileChange.java` | one changed path: kind letter, staged flag, insertions/deletions |
| `ChangeListAdapter.java` | sectioned list (`CHANGES` / `HISTORY`) on top of `ListAdapter` |
| `fragment_source_control.xml` | repo header + branch row + commit box + list |
| `item_change_file.xml` | path, kind pill, `+n −m` counter |
| `git/status/GitStatusReader.java` | **in `git/`**, the only place that touches JGit |

## 1. Models (no JGit, no Android)

```java
package com.eup.codeopsstudio.ui.explore.vcs.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** One changed file in the working tree or the index. */
public final class FileChange {

  public enum Kind { ADDED, MODIFIED, DELETED, RENAMED, UNTRACKED, CONFLICT }

  private final String path;
  private final Kind kind;
  private final boolean staged;
  private final int insertions;
  private final int deletions;
  @Nullable private final String oldPath;

  public FileChange(@NonNull String path, @NonNull Kind kind, boolean staged,
                    int insertions, int deletions, @Nullable String oldPath) {
    this.path = path;
    this.kind = kind;
    this.staged = staged;
    this.insertions = insertions;
    this.deletions = deletions;
    this.oldPath = oldPath;
  }

  @NonNull public String path() { return path; }
  @NonNull public Kind kind() { return kind; }
  public boolean staged() { return staged; }
  public int insertions() { return insertions; }
  public int deletions() { return deletions; }
  @Nullable public String oldPath() { return oldPath; }

  /** Single-letter status as git prints it: A M D R ? U. */
  @NonNull
  public String letter() {
    switch (kind) {
      case ADDED: return "A";
      case DELETED: return "D";
      case RENAMED: return "R";
      case UNTRACKED: return "?";
      case CONFLICT: return "U";
      default: return "M";
    }
  }

  @NonNull
  public String fileName() {
    int slash = path.lastIndexOf('/');
    return slash < 0 ? path : path.substring(slash + 1);
  }

  /** Directory part, or {@code ""} for a file at the repo root. */
  @NonNull
  public String parentPath() {
    int slash = path.lastIndexOf('/');
    return slash < 0 ? "" : path.substring(0, slash);
  }
}
```

```java
package com.eup.codeopsstudio.ui.explore.vcs.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;

/** Everything the Source Control pane draws, from one read of the repo. */
public final class RepoScreenState {

  public static final RepoScreenState NO_REPO =
      new RepoScreenState(null, null, null, 0, 0, List.of(), List.of(), List.of());

  @Nullable private final String rootPath;
  @Nullable private final String branch;
  @Nullable private final String headCommitShort;
  private final int ahead;
  private final int behind;
  private final List<FileChange> staged;
  private final List<FileChange> unstaged;
  private final List<CommitRow> history;

  public RepoScreenState(@Nullable String rootPath, @Nullable String branch,
                         @Nullable String headCommitShort, int ahead, int behind,
                         @NonNull List<FileChange> staged,
                         @NonNull List<FileChange> unstaged,
                         @NonNull List<CommitRow> history) { /* assign */ }

  public boolean hasRepo() { return rootPath != null; }
  public int changeCount() { return staged.size() + unstaged.size(); }

  @NonNull public List<FileChange> staged() { return staged; }
  @NonNull public List<FileChange> unstaged() { return unstaged; }
  @NonNull public List<CommitRow> history() { return history; }
  @Nullable public String branch() { return branch; }
  @Nullable public String rootPath() { return rootPath; }
  public int ahead() { return ahead; }
  public int behind() { return behind; }

  /** One history line; deliberately not a `RevCommit`. */
  public static final class CommitRow {
    public final String shortHash;
    public final String summary;
    public final String author;
    public final long epochMillis;

    public CommitRow(String shortHash, String summary, String author, long epochMillis) {
      this.shortHash = shortHash;
      this.summary = summary;
      this.author = author;
      this.epochMillis = epochMillis;
    }
  }
}
```

Timestamps go through `logic-core`'s
`DateFormats.format(epochMillis, pattern, locale, zone)` with
`Constants.IDE_LOGS_DATE_FORMAT` (or a relative "3 days ago" helper) — do not
add another `SimpleDateFormat` in the fragment.

## 2. The JGit side stays in `git/`

`git/status/GitStatusReader.java` (suggested; note the package — **not**
`ui/`):

```java
package com.eup.codeopsstudio.git.status;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.eup.codeopsstudio.ui.explore.vcs.model.FileChange;
import com.eup.codeopsstudio.ui.explore.vcs.model.RepoScreenState;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.Status;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

/** Reads a working copy with JGit; the UI layer never imports JGit. */
public final class GitStatusReader {

  private static final int HISTORY_LIMIT = 50;

  /** Walks up from {@code start} looking for a `.git` directory/file. */
  @Nullable
  public File findRepositoryRoot(@NonNull File start) {
    File dir = start.isDirectory() ? start : start.getParentFile();
    while (dir != null) {
      if (new File(dir, ".git").exists()) return dir;
      dir = dir.getParentFile();
    }
    return null;
  }

  @NonNull
  public RepoScreenState read(@NonNull File projectDir) throws GitAPIException {
    File root = findRepositoryRoot(projectDir);
    if (root == null) return RepoScreenState.NO_REPO;

    try (Repository repo = new FileRepositoryBuilder().setWorkTree(root).build();
         Git git = new Git(repo)) {
      Status status = git.status().call();

      List<FileChange> staged = new ArrayList<>();
      status.getAdded().forEach(p -> staged.add(new FileChange(p, FileChange.Kind.ADDED, true, 0, 0, null)));
      status.getChanged().forEach(p -> staged.add(new FileChange(p, FileChange.Kind.MODIFIED, true, 0, 0, null)));
      status.getRemoved().forEach(p -> staged.add(new FileChange(p, FileChange.Kind.DELETED, true, 0, 0, null)));

      List<FileChange> unstaged = new ArrayList<>();
      status.getModified().forEach(p -> unstaged.add(new FileChange(p, FileChange.Kind.MODIFIED, false, 0, 0, null)));
      status.getMissing().forEach(p -> unstaged.add(new FileChange(p, FileChange.Kind.DELETED, false, 0, 0, null)));
      status.getUntracked().forEach(p -> unstaged.add(new FileChange(p, FileChange.Kind.UNTRACKED, false, 0, 0, null)));
      status.getConflicting().forEach(p -> unstaged.add(new FileChange(p, FileChange.Kind.CONFLICT, false, 0, 0, null)));

      ObjectId head = repo.resolve(org.eclipse.jgit.lib.Constants.HEAD);
      String branch = repo.getBranch();
      List<RepoScreenState.CommitRow> history = new ArrayList<>();
      if (head != null) {
        try (var walk = new org.eclipse.jgit.revwalk.RevWalk(repo)) {
          walk.markStart(walk.parseCommit(head));
          int n = 0;
          for (RevCommit c : walk) {
            if (n++ >= HISTORY_LIMIT) break;
            history.add(new RepoScreenState.CommitRow(
                c.abbreviate(7).name(), c.getShortMessage(),
                c.getAuthorIdent().getName(), c.getCommitTime() * 1000L));
          }
        }
      }
      return new RepoScreenState(root.getAbsolutePath(), branch,
          head == null ? null : head.abbreviate(7).name(),
          0, 0, staged, unstaged, history);
    } catch (java.io.IOException e) {
      throw new GitAPIException(e.getMessage()) { };
    }
  }
}
```

Two caveats worth stating because they will bite when this is applied:

- `insertions`/`deletions` are left at `0` above. Real counts need a
  `DiffFormatter` per path; do that in a second pass and only for *visible*
  rows — computing it for a 3 000-file tree on the UI thread is the fastest way
  to make the pane feel broken.
- `Status` also reports ignored/untracked-folder modes; keep the default
  (`setIgnoreSubmodules(Style.DIRTY)`) and never enable
  `getUncommittedChanges()` on the whole tree.

## 3. The pane

`fragment_source_control.xml` (top to bottom): repo header, branch/remote row,
commit box, then the sectioned list. Ids below are the ones the fragment
binds; there is nothing to keep compatible because the current
`fragment_vsc.xml` has no ids.

```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <!-- header: repo name + overflow (+ fetch, pull) -->
    <include layout="@layout/view_source_control_header" />

    <!-- branch row: ⎇ main · ↑2 ↓0 · 3 changes -->
    <TextView
        android:id="@+id/branchRow"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="?attr/selectableItemBackground"
        android:drawablePadding="8dp"
        android:fontFamily="monospace"
        android:paddingHorizontal="16dp"
        android:paddingVertical="8dp"
        android:textSize="12sp"
        tools:text="⎇ main   ↑2 ↓0   3 changes" />

    <!-- commit box -->
    <include layout="@layout/view_commit_box" />

    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/changeList"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:clipToPadding="false"
        android:paddingBottom="88dp"
        tools:listitem="@layout/item_change_file" />

    <!-- empty / no-repo state (flipper sibling) -->
    <LinearLayout
        android:id="@+id/noRepoState"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:gravity="center"
        android:orientation="vertical"
        android:padding="24dp"
        android:visibility="gone">

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="@string/source_control_no_repo"
            android:textAppearance="?attr/textAppearanceBodyMedium" />

        <com.google.android.material.button.MaterialButton
            android:id="@+id/cloneButton"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:text="@string/action_clone_repository"
            app:icon="@drawable/ic_git" />
    </LinearLayout>
</LinearLayout>
```

`view_commit_box.xml`: multiline `TextInputLayout` (`commitMessage`) with
`maxLines="4"`, a `commitButton` (`MaterialButton`, disabled while the message
is blank or nothing is staged) and a `commitOptions` icon button (amend,
sign-off). The mockup's commit button is `?attr/colorPrimary` with
`?attr/colorOnPrimary` text — no new colours.

## 4. Adapter

`ChangeListAdapter` is a `ListAdapter<ChangeListAdapter.Row, RecyclerView.ViewHolder>`
with two view types on top of the two row kinds:

```java
public sealed interface Row permits Section, Change {
  long id();
}

public record Section(String label, int count) implements Row {
  @Override public long id() { return label.hashCode(); }
}

public record Change(FileChange change) implements Row {
  @Override public long id() { return change.staged() ? 1_000L + change.path().hashCode()
                                                     : change.path().hashCode(); }
}
```

`flatten(RepoScreenState)` produces `Section("CHANGES", n)`, staged rows,
`Section("HISTORY", m)`, history rows (a third `HistoryRow` if you want the
hash + summary in the same list). `areItemsTheSame` compares `id()`, and
`areContentsTheSame` compares the whole record — with `record`s that is free.

In `onBindViewHolder` for `Change`, set the kind pill letter + colour
(`?attr/colorError` for `CONFLICT`/`DELETED`, `?attr/colorPrimary` for
`ADDED`, `?attr/colorOnSurfaceVariant` otherwise), the file name in
`?attr/colorOnSurface` and the parent path in `?attr/colorOnSurfaceVariant`
(elided *start*, so the tail of a deep path stays visible), and the
`+n −m` counter in `logic-core`-formatted text. Row click → open a diff
(`MainViewModel.openEditorFile` for now, a real diff viewer later); long press
→ stage/unstage/discard menu.

## 5. Fragment + wiring

```java
public final class SourceControlFragment extends Fragment {

  private static final String ARG_DIR = "dir";

  public static SourceControlFragment newInstance(@Nullable String projectDir) {
    SourceControlFragment f = new SourceControlFragment();
    Bundle args = new Bundle();
    args.putString(ARG_DIR, projectDir);
    f.setArguments(args);
    return f;
  }

  private final GitStatusReader reader = new GitStatusReader();
  private final ExecutorService io = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());
  private ChangeListAdapter adapter;
  private int generation;                       // drop stale results

  private void refresh() {
    String dir = getArguments() == null ? null : getArguments().getString(ARG_DIR);
    if (dir == null) { renderNoRepo(); return; }
    int ticket = ++generation;
    AsyncTask.runNonCancelable(
        () -> reader.read(new File(dir)),
        state -> { if (ticket == generation) render(state); },
        error -> { if (ticket == generation) renderNoRepo(); });
  }
}
```

- `AsyncTask.runNonCancelable(Callable, Callback)` already posts to the main
  thread (see `common/.../AsyncTask`), so no `Handler` is needed in the real
  version — it is shown above only to make the "drop stale results" rule
  explicit.
- Refresh points: `onResume`, after every stage/unstage/commit, after a
  successful clone (`GitUI` listener), and when the tree pane changes
  directory — `MainViewModel.setTreeViewFragmentTreeDir(File)` is the single
  place that knows the current project, so observe the same `LiveData` that
  `TreeViewFragment:138` observes.
- Wire `cloneButton` to the existing clone flow instead of re-implementing it:
  `new GitUI(requireContext()).cloneRepository(...)` is what `WelcomePane:101`
  already does.
- Keep `VersionSourceControlFragment` as a deprecated shim that returns
  `SourceControlFragment.newInstance(dir)` (or repoint `nav_vscFragment` in
  `nav_graph.xml` and delete the stub) — the drawer/menu references
  `action_source_control` and the nav id must keep resolving.

## 6. What this pane is *not*

Fetch/Pull/Push are not implemented anywhere yet (only `CloneTask` and the
generic `GitTask`/`BatchProgressMonitor` exist). The mockup's overflow menu
therefore lists them as **disabled until** a `GitRemoteTask` exists — do not
ship menu entries that silently do nothing. Similarly, `ahead`/`behind` are
hard-coded to `0` above until a `RevWalk` against the tracking ref is added.
