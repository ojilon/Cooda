# 06 — Build & CI suggestions

## What changed on this branch

- `.github/workflows/build.yml`: setup-java `17` → `21`, because
  `constants.gradle` sets `javaSourceVersion = javaTargetVersion = 21`
  (a JDK 17 cannot compile `--release 21`).
- `GRADLE_USAGE.md`: minimum JDK now says 21 in all four places.
- `settings.gradle`: `:modules:logic-core` included.
- `common/build.gradle`: `api project(":modules:logic-core")`.
- `native/bridge/build.gradle`: `implementation project(":modules:logic-core")`.
- `modules/ast-core/build.gradle`: switched from `android.library` to
  `java-library` with `compileOnly(libs.androidx.annotation)` (the module
  has no Android code, resources or manifest; its AndroidManifest is
  `<manifest />`). Publishing block kept.

---

## 1. Enable the unit-test step in CI

The workflow has the test step commented out (lines 78–80):

```yaml
        # Run Tests Build
        # - name: Run gradle tests
        # run: ./gradlew test
```

`./gradlew test` runs JVM unit tests for all modules, including the new
`:modules:logic-core` suite. It does **not** need an emulator. Suggested
replacement (keep the comment style of the file):

```yaml
      # Run JVM unit tests (logic-core, app, modules)
      - name: Run gradle unit tests
        run: ./gradlew test
```

If you want a faster gate for the pure module only, use:

```yaml
      - name: Run logic-core tests
        run: ./gradlew :modules:logic-core:test
```

Both are safe to run before the decrypt steps only if `google-services.json`
is not required at configuration time — in this project `app/build.gradle`
applies `google-services-dummy.gradle` and `google-services` conditionally, so
placing the step after the decrypt steps (as today's comment does) is the
correct spot.

---

## 2. Add the tooling checks to CI

`tools/gen_odin_tables.py --check` fails if `native/odin/tables.odin` drifts
from `BinaryTables.java`. `tools/map_sources.py --check` fails if
`docs/SOURCE_MAP.md` / `docs/source-map.json` are stale after code moves.
Both are stdlib-only Python 3, no dependencies. Add before the Gradle build
(cheap fail-fast):

```yaml
      - name: Check generated docs and tables
        run: |
          python3 tools/gen_odin_tables.py --check
          python3 tools/map_sources.py --check
```

If you do not want a docs move to block CI, keep only the first line.

---

## 3. `app/build.gradle` — remove the dead CMake block (from doc 02 §9)

`externalNativeBuild { cmake { ... } }` remains in `defaultConfig` even
though no `CMakeLists.txt` exists. Delete that block; keep:

```groovy
        // JNI: ABI filters for libcooda_native (built by native/build-android.ps1)
        ndk {
            abiFilters 'armeabi-v7a', 'arm64-v8a', 'x86', 'x86_64'
        }
```

Two follow-ups with the same `ndk` block:

- The PowerShell script only produces `arm64-v8a`. Either reduce
  `abiFilters` to `'arm64-v8a'` (Java fallbacks cover other ABIs) or extend
  the script (`-target:linux_arm32` for `armeabi-v7a`; `x86`/`x86_64` are
  emulator ABIs and need `-target:linux_amd64`).
- `ndkVersion "30.0.16248370"` is only needed for the NDK link step done by
  the PS script; Gradle uses it only if something invokes the NDK. Harmless,
  but it forces the NDK download on CI. If CI does not build the `.so`,
  removing `ndkVersion` (and the `ndk` block) from `app/build.gradle` avoids
  downloading the NDK on GitHub runners. Keep it if you plan to add a CI
  step that calls `native/build-android.ps1` (needs `odin` on the runner,
  which setup-java + a manual Odin install would have to provide).

---

## 4. Gradle cache duplication in `gradle.properties`

```properties
org.gradle.caching=true
org.gradle.caching = true
```

The second line is a duplicate (both enable the same feature). Remove one.

---

## 5. `modules/plugin/runtime` — namespace differs from the rest

`modules/plugin/runtime/build.gradle` uses
`namespace 'com.codeops.plugin.runtime'` while `:modules:plugin:sdk` and the
app use `com.eup.*` / `com.github.ojilon.cooda.*`. It is purely cosmetic
(R class package); align it when touching the module, e.g.
`com.eup.codeops.plugin.runtime`, and update imports of its `R` if any.

---

## 6. Release / publishing notes

- `:modules:ast-core` is now a `java-library`; its `publishing` block uses
  `from components.java` (supported by the `java-library` plugin's
  `java` component). The old `singleVariant("release")` came from AGP and is
  gone. Verify `./gradlew :modules:ast-core:publishToMavenLocal` when
  network is available.
- `:modules:logic-core` has no publishing block (it is consumed as a project
  dependency). If you later publish it, copy the `maven-publish` block from
  `ast-core`.
- The CI "Extract versionName" step (`./gradlew printVersion --quiet`) is
  unaffected; `printVersion` is registered in `app/build.gradle`.

---

## 7. Optional CI additions

```yaml
      - name: Odin self-check (if odin is installed)
        if: ${{ env.ODIN_INSTALLED == 'true' }}
        run: odin run native/selfcheck
```

Only add this if you install Odin on the runner; GitHub's `ubuntu-latest`
does not ship it. Installing from `odin-lang/Odin` releases works with
`wget https://github.com/odin-lang/Odin/releases/download/<tag>/odin-linux-amd64-<tag>.tar.gz`
(archives are ~100 MB). Keep it optional so the main build never depends on
it.

---

## 8. Checklist

- [ ] Uncomment `./gradlew test` in `.github/workflows/build.yml` (JDK 21 done)
- [ ] Add `tools/*.py --check` step
- [ ] Delete `externalNativeBuild { cmake … }` in `app/build.gradle`
- [ ] Decide `abiFilters` vs PS script ABIs; `ndkVersion` on CI
- [ ] Remove duplicate `org.gradle.caching` line
- [ ] (Optional) align `modules/plugin/runtime` namespace
- [ ] Verify `:modules:ast-core:publishToMavenLocal` once network is available
