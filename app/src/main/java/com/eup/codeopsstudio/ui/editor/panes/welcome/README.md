# `ui/editor/panes/welcome/` — Welcome / home pane (suggested new package)

**Status: proposed — snippets only, nothing compiled, no app code changed.**
Concept image:
[`docs/suggestions/assets/ui-welcome-home.png`](../../../../../../../../../../../docs/suggestions/assets/ui-welcome-home.png)
(light theme) · overview:
[`docs/suggestions/08-ui-refresh.md`](../../../../../../../../../../../docs/suggestions/08-ui-refresh.md).

`ui/editor/panes/WelcomePane.java` + `layout_pane_welcome.xml` are a working
but 2019-shaped screen: a nested `NestedScrollView`, a headline, two loose
buttons (`import_zip_btn`, `recent_project_btn`), an "OPTIONS" header and four
stacked full-width `MaterialButton`s, and a "don't show again" checkbox at the
bottom. Every action is dispatched through
`callFragmentMethod(MainFragment.TAG, "…FromManager")`, i.e. a reflective
lookup of `MainFragment` by tag.

The mockup keeps the same five actions but reorganises them into a home
surface: brand tile, palette entry point, 2×2 quick-action grid, recent
project cards, and a footer link to the full recents sheet.

| File | Purpose |
| --- | --- |
| `WelcomeActions.java` | the five actions as data: id, label, icon, and how to run |
| `WelcomeRecentsAdapter.java` | recent-project cards, driven by `Recents` + `Project` |
| `view_welcome_home.xml` | replacement content for `layout_pane_welcome.xml` |
| `item_welcome_action.xml` | one tile of the 2×2 grid |
| `item_welcome_recent.xml` | one recent card |

## 1. Actions as data

Ids `new_file`, `open_file`, `open_folder`, `git_vcs`, `import_zip_btn` and
`recent_project_btn` already exist in the layout and are bound in
`WelcomePane.onViewCreated`. Keeping them as the tile ids means `WelcomePane`
keeps compiling while the layout is swapped.

```java
package com.eup.codeopsstudio.ui.editor.panes.welcome;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import com.eup.codeopsstudio.R;

/** One quick action on the Welcome pane. */
public enum WelcomeActions {
  NEW_FILE(R.id.new_file, R.string.new_file, R.drawable.ic_add, Kind.MAIN_FRAGMENT,
      "createFileFromManager"),
  OPEN_FILE(R.id.open_file, R.string.open_file, R.drawable.ic_file, Kind.MAIN_FRAGMENT,
      "openFileFromManager"),
  OPEN_FOLDER(R.id.open_folder, R.string.open_folder, R.drawable.ic_folder,
      Kind.MAIN_FRAGMENT, "openFolderFromManager"),
  CLONE(R.id.git_vcs, R.string.action_clone_repository, R.drawable.ic_git, Kind.CLONE, null),
  IMPORT_ZIP(R.id.import_zip_btn, R.string.import_zip, R.drawable.ic_archive,
      Kind.MAIN_FRAGMENT, "openZipFileFromManager"),
  RECENTS(R.id.recent_project_btn, R.string.recent_projects, R.drawable.ic_history,
      Kind.RECENTS_SHEET, null);

  public enum Kind { MAIN_FRAGMENT, CLONE, RECENTS_SHEET }

  @IdRes private final int id;
  @StringRes private final int labelRes;
  @DrawableRes private final int iconRes;
  private final Kind kind;
  private final String mainFragmentMethod;

  WelcomeActions(@IdRes int id, @StringRes int labelRes, @DrawableRes int iconRes, Kind kind,
                 String mainFragmentMethod) {
    this.id = id;
    this.labelRes = labelRes;
    this.iconRes = iconRes;
    this.kind = kind;
    this.mainFragmentMethod = mainFragmentMethod;
  }

  @IdRes public int id() { return id; }
  @StringRes public int labelRes() { return labelRes; }
  @DrawableRes public int iconRes() { return iconRes; }
  public Kind kind() { return kind; }
  public String mainFragmentMethod() { return mainFragmentMethod; }

  @NonNull
  public static WelcomeActions forId(@IdRes int id) {
    for (WelcomeActions a : values()) if (a.id == id) return a;
    throw new IllegalArgumentException("Unknown welcome action id: " + id);
  }
}
```

The `MAIN_FRAGMENT` kind is the ugly part and it should not survive the
rewrite: those four entries exist only because `WelcomePane` cannot reach
`MainFragment` without a reflective call. Replace the reflection with typed
commands once (outside the scope of this note), e.g. a `MainViewModel` event:

```java
// ui/editor/panes/welcome/README.md suggestion — MainViewModel addition
private final MutableLiveData<MainCommand> commands = new MutableLiveData<>();

public void post(MainCommand command) { commands.setValue(command); }
public LiveData<MainCommand> commands() { return commands; }

public sealed interface MainCommand
    permits NewFile, OpenFile, OpenFolder, ImportZip, ShowRecents { }
public record NewFile() implements MainCommand { }
public record OpenFile() implements MainCommand { }
public record OpenFolder() implements MainCommand { }
public record ImportZip() implements MainCommand { }
public record ShowRecents() implements MainCommand { }
```

`MainFragment` then observes `commands()` and calls the same
`createFileFromManager()` etc. it exposes today (`callFragmentMethod` keeps
working as a temporary shim). `CLONE` and `RECENTS_SHEET` need no change:
`WelcomePane:101` already builds `new GitUI(requireContext())` and shows
`RecentProjectsBottomSheetDialogFragment`.

## 2. Layout

`view_welcome_home.xml` — root `NestedScrollView` → `ConstraintLayout`,
`fillViewport="true"`, max content width 560 dp centred so the pane does not
stretch into a single column on tablets (there is a `sw600dp` values variant
already).

```xml
<androidx.core.widget.NestedScrollView
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true">

    <androidx.constraintlayout.widget.ConstraintLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:paddingHorizontal="24dp"
        android:paddingTop="32dp"
        android:paddingBottom="24dp">

        <!-- brand tile: the generated Cooda mark on colorPrimaryContainer -->
        <ImageView
            android:id="@+id/brand_mark"
            android:layout_width="56dp"
            android:layout_height="56dp"
            android:background="@drawable/welcome_brand_tile"
            android:contentDescription="@string/app_name"
            android:padding="10dp"
            android:src="@drawable/ic_codeopsstudio"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

        <TextView
            android:id="@+id/welcome_tv"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginStart="16dp"
            android:text="@string/app_name"
            android:textAppearance="?attr/textAppearanceHeadlineSmall"
            app:layout_constraintBottom_toBottomOf="@id/brand_mark"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintStart_toEndOf="@id/brand_mark"
            app:layout_constraintTop_toTopOf="@id/brand_mark" />

        <TextView
            android:id="@+id/slogan_tv"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="2dp"
            android:textAppearance="?attr/textAppearanceBodySmall"
            android:textColor="?attr/colorOnSurfaceVariant"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintStart_toStartOf="@id/welcome_tv"
            app:layout_constraintTop_toBottomOf="@id/welcome_tv" />

        <!-- palette entry: looks like a search field, opens the palette -->
        <com.google.android.material.card.MaterialCardView
            android:id="@+id/palette_entry"
            android:layout_width="0dp"
            android:layout_height="48dp"
            android:layout_marginTop="24dp"
            android:clickable="true"
            android:focusable="true"
            app:cardBackgroundColor="?attr/colorSurfaceContainerHigh"
            app:cardCornerRadius="12dp"
            app:cardElevation="0dp"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/brand_mark"
            app:strokeWidth="0dp">

            <TextView
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:drawableStart="@drawable/ic_search"
                android:drawablePadding="12dp"
                android:drawableTint="?attr/colorOnSurfaceVariant"
                android:gravity="center_vertical"
                android:paddingHorizontal="16dp"
                android:text="@string/welcome_palette_hint"
                android:textColor="?attr/colorOnSurfaceVariant"
                android:textSize="14sp" />
        </com.google.android.material.card.MaterialCardView>

        <TextView
            android:id="@+id/options_header_tv"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="24dp"
            android:text="@string/welcome_quick_actions"
            android:textAppearance="?attr/textAppearanceLabelLarge"
            android:textColor="?attr/colorOnSurfaceVariant"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/palette_entry" />

        <!-- 2x2 grid: two rows of two tiles, equal weights -->
        <LinearLayout
            android:id="@+id/quick_actions_row_1"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:orientation="horizontal"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/options_header_tv">

            <include android:id="@+id/new_file" layout="@layout/item_welcome_action"
                android:layout_width="0dp" android:layout_height="wrap_content"
                android:layout_weight="1" />

            <include android:id="@+id/open_file" layout="@layout/item_welcome_action"
                android:layout_width="0dp" android:layout_height="wrap_content"
                android:layout_marginStart="8dp" android:layout_weight="1" />
        </LinearLayout>

        <LinearLayout
            android:id="@+id/quick_actions_row_2"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:orientation="horizontal"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/quick_actions_row_1">

            <include android:id="@+id/open_folder" layout="@layout/item_welcome_action"
                android:layout_width="0dp" android:layout_height="wrap_content"
                android:layout_weight="1" />

            <include android:id="@+id/git_vcs" layout="@layout/item_welcome_action"
                android:layout_width="0dp" android:layout_height="wrap_content"
                android:layout_marginStart="8dp" android:layout_weight="1" />
        </LinearLayout>

        <!-- recents -->
        <TextView
            android:id="@+id/recents_header"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="24dp"
            android:text="@string/recent_projects"
            android:textAppearance="?attr/textAppearanceLabelLarge"
            android:textColor="?attr/colorOnSurfaceVariant"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/quick_actions_row_2" />

        <androidx.recyclerview.widget.RecyclerView
            android:id="@+id/welcome_recents"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:nestedScrollingEnabled="false"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/recents_header"
            tools:listitem="@layout/item_welcome_recent" />

        <com.google.android.material.button.MaterialButton
            android:id="@+id/recent_project_btn"
            style="@style/Widget.Material3.Button.TextButton"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="@string/welcome_all_recents"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/welcome_recents" />

        <com.google.android.material.button.MaterialButton
            android:id="@+id/import_zip_btn"
            style="@style/Widget.Material3.Button.TextButton"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="@string/import_zip"
            app:layout_constraintBottom_toBottomOf="@id/recent_project_btn"
            app:layout_constraintEnd_toEndOf="parent" />

        <CheckBox
            android:id="@+id/welcome_checkbox"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginTop="16dp"
            android:textSize="12sp"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toBottomOf="@id/recent_project_btn" />
    </androidx.constraintlayout.widget.ConstraintLayout>
</androidx.core.widget.NestedScrollView>
```

`item_welcome_action.xml` is a `MaterialCardView` (`?attr/colorSurfaceContainerLow`,
12 dp radius, no elevation) containing an icon on `?attr/colorPrimary` and a
label; the tile is 88 dp tall, `android:foreground="?attr/selectableItemBackground"`.

## 3. Recents cards

Reuse the existing model — `Recents.initialize(context).getRecentProjects()`
returns `List<Project>` (already pruned of deleted paths) and `Project` has
`getFile()`, plus history metadata. `ProjectAdapter` is bound to
`recent_project_item.xml` and has an `EMPTY_VIEW` fallback; the welcome pane
wants a lighter card and only four rows, so give it a small adapter:

```java
package com.eup.codeopsstudio.ui.editor.panes.welcome;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.eup.codeopsstudio.databinding.ItemWelcomeRecentBinding;
import com.eup.codeopsstudio.ui.recents.models.Project;

/** Four-shaped recent project list for the Welcome pane. */
public final class WelcomeRecentsAdapter extends ListAdapter<Project, WelcomeRecentsAdapter.Holder> {

  public interface OnProjectClick {
    void onClick(@NonNull Project project);
  }

  private static final int MAX_ROWS = 4;

  private final OnProjectClick onProjectClick;

  public WelcomeRecentsAdapter(@NonNull OnProjectClick onProjectClick) {
    super(DIFF);
    this.onProjectClick = onProjectClick;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    return new Holder(ItemWelcomeRecentBinding.inflate(
        LayoutInflater.from(parent.getContext()), parent, false));
  }

  @Override
  public void onBindViewHolder(@NonNull Holder holder, int position) {
    holder.bind(getItem(position));
  }

  @Override
  public int getItemCount() {
    return Math.min(super.getItemCount(), MAX_ROWS);
  }

  final class Holder extends RecyclerView.ViewHolder {

    private final ItemWelcomeRecentBinding binding;

    Holder(@NonNull ItemWelcomeRecentBinding binding) {
      super(binding.getRoot());
      this.binding = binding;
      binding.getRoot().setOnClickListener(
          v -> {
            int pos = getAbsoluteAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) onProjectClick.onClick(getItem(pos));
          });
    }

    void bind(@NonNull Project project) {
      binding.fileName.setText(project.getFile().getName());
      // parent path, ellipsised at the START so the tail stays visible
      binding.filePath.setText(project.getFile().getParent());
      binding.fileIcon.setImageResource(
          com.eup.codeopsstudio.ui.file.tree.FileTreeAdapter.iconFor(project.getFile()));
    }
  }

  private static final DiffUtil.ItemCallback<Project> DIFF =
      new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull Project a, @NonNull Project b) {
          return a.getFile().getAbsolutePath().equals(b.getFile().getAbsolutePath());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Project a, @NonNull Project b) {
          return a.getFile().lastModified() == b.getFile().lastModified();
        }
      };
}
```

`FileTreeAdapter.iconFor(File)` is a suggestion (a small `static` helper over
`ExtensionTable.getExtensionIcon(fileName)`); if it does not exist, call
`new ExtensionTable(context).getExtensionIcon(file.getName())` directly.

## 4. Wiring

```java
// WelcomePane.onViewCreated — suggested additions
for (WelcomeActions action : WelcomeActions.values()) {
  View v = binding.getRoot().findViewById(action.id());
  if (v != null) v.setOnClickListener(x -> run(action));
}

binding.paletteEntry.setOnClickListener(v -> openPalette());

welcomeRecents = new WelcomeRecentsAdapter(
    project -> mainViewModel.openEditorFile(project.getFile()));   // or open the folder
binding.welcomeRecents.setLayoutManager(new LinearLayoutManager(requireContext()));
binding.welcomeRecents.setAdapter(welcomeRecents);
binding.welcomeRecents.setItemAnimator(null);                       // same reason as the palette
```

`openPalette()` must account for the pane being an editor pane: `WelcomePane`
is a `Pane`, not a `CodeEditorPane`, and `CommandPaletteDialog.newGlobalInstance`
takes a `CodeEditorPane` (`PaletteRegistry` passes it to `SyntaxProvider` and
`LineProvider`). Pass the focused code editor if one exists, otherwise `null`
and let the pane-independent providers (`ActionProvider`, `FileProvider`,
`HelpProvider`, `WindowProvider`) answer — and confirm those providers
null-check the pane before exposing actions that need it. That check is the
one real prerequisite for a palette on the home screen.

Refresh recents in `onResume()` (a project may have been created or deleted
while the pane was alive) — `Recents.getRecentProjects()` prunes missing
paths, so calling it is safe but is disk I/O: run it through
`AsyncTask.runNonCancelable` and submit the result on the main thread.

## 5. What stays

- `welcome_checkbox` ("show this pane") and its preference listener stay as
  they are; the redesign only moves them to the bottom.
- `PreferencesUtils.canShowWelcomePanel()` gating in
  `EmptyPaneWindow`/`PaneFactoryImpl` is untouched.
- The ZIP import path (`ZIPFilePickerDialogFragment`, `ZIPArchive`) and the
  clone path (`GitUI.showCloneDialog(project -> mainViewModel.setTreeViewFragmentTreeDir(project))`)
  are reused verbatim; the mockup only changes their entry points from
  full-width buttons to tiles/text buttons.
