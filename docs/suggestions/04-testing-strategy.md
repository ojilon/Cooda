# 04 — Testing strategy: what to test, where, and how

## Current state of tests

| Location | Count | Notes |
| --- | --- | --- |
| `modules/logic-core/src/test/java/...` | 6 classes | **New on this branch**: `BinaryClassifierTest`, `TextCodecTest`, `FileNamesTest`, `VersionOrderTest`, `LoggingCoreTest`, `FileNameOrderTest` (JUnit 4) |
| `app/src/test/java/.../ExampleUnitTest.java` | 1 | Placeholder (`2 + 2 == 4`) |
| `app/src/androidTest/java/.../ExampleInstrumentedTest.java` | 1 | Placeholder |
| `modules/plugin/runtime/src/{test,androidTest}` | 2 | Placeholder |

`app` depends on `testImplementation libs.other.junit` already.
`modules/logic-core/build.gradle` has the same dependency. No Robolectric or
Mockito in the version catalog yet (`gradle/libs.versions.toml` only has
JUnit 4.13.2 / ext-junit / espresso).

Run the pure tests with:

```shell
./gradlew :modules:logic-core:test
./gradlew testDebugUnitTest   # everything with JVM unit tests
```

---

## 1. What belongs in `:modules:logic-core` (no Android)

The module compiles as a plain `java-library`; anything added here must not
import `android.*`/`androidx.*` (enforced by the build, not by convention).

Already covered:

| Class | Test class | Covered behaviour |
| --- | --- | --- |
| `BinaryClassifier` | `BinaryClassifierTest` | text not binary, PNG magic binary, strict policy text/binary extension precedence, threshold interpolation (`6 → 3 → 1`), invalid aggressiveness, `extensionOf`, UTF-8 sample validation |
| `TextCodec` | `TextCodecTest` | Base64 padded/round-trip, unpadded input, binary encode/decode, HTML entities, URL encode/decode + malformed `%` |
| `FileNames` | `FileNamesTest` | extension rules, `nameWithoutExtension` only-strips-last-dot, `findFreeName` counter, `isValidTextFile` |
| `VersionOrder` | `VersionOrderTest` | numeric core, stage order, label prefix, normalization |
| `FileNameOrder` | `FileNameOrderTest` | directories-first, case modes, nulls first |
| `CoodaLog`, `LogGate`, `LogFormatter`, `StackTraces` | `LoggingCoreTest` | release gate (debug hidden, WARN/ERROR pass), origin + trace on error, formatter line/compact, failing sink isolation |

**Suggested additions** (pure, no new deps):

1. `SliceTest` — `Slice` is currently untested:
   ```java
   @Test public void betweenClampsOutOfRangeBounds() {
     assertEquals("hello", Slice.between("hello", -3, 99));
     assertEquals("", Slice.between(null, 0, 3));
     assertEquals("ell", Slice.between("hello", 1, 4));
   }
   @Test public void truncateUsesEllipsis() {
     assertEquals("he…", Slice.truncate("hello", 3));
     assertEquals("hello", Slice.truncate("hello", 10));
   }
   ```
2. `CommandIndexTest` — duplicate keys, case-insensitivity, `startsWith` ordering:
   ```java
   @Test public void duplicateKeysKeepEveryValue() {
     CommandIndex<String> index = new CommandIndex<>();
     index.put("Open File", "a");
     index.put("open file", "b");
     assertEquals(List.of("a", "b"), index.get("OPEN FILE"));
     assertEquals(2, index.startsWith("open").size());
   }
   ```
3. `DateFormatsTest` — `DateFormats` uses `java.time` (fine on JVM):
   ```java
   @Test public void formatsInUtcWhenZoneUnknown() {
     // 2026-01-02T03:04:05.006Z
     long millis = 1767323045006L;
     assertEquals("2026-01-02 03:04:05.006",
         DateFormats.format(millis, "yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT, "Not/AZone"));
   }
   ```
   (Compute the epoch value with `Instant.parse(...)` to avoid hard-coding.)
4. `OriginAwareTest` — `StackTraces.isInternal` must return `false` for test
   classes: already implied by `LoggingCoreTest#errorCarriesOriginAndStackTrace`,
   but a direct assertion documents the rule:
   ```java
   @Test public void testClassesAreNeverInternal() {
     assertFalse(StackTraces.isInternal("com.github.ojilon.cooda.logic.logging.LoggingCoreTest"));
     assertTrue(StackTraces.isInternal("com.github.ojilon.cooda.logic.logging.CoodaLog"));
   }
   ```
5. `BinaryTablesTest` — guard against table regressions (e.g. the `msg_` bug):
   ```java
   @Test public void textExtensionsHaveNoMsgPrefix() {
     for (String ext : BinaryTables.TEXT_FILE_EXTENSIONS) {
       assertFalse(ext, ext.startsWith("msg_"));
       assertEquals(ext, ext.toLowerCase(Locale.ROOT));
     }
   }
   ```
   (And the same invariant for `BINARY_FILE_FORMATS` — lowercase, no dot.)

---

## 2. What belongs in `app` JVM unit tests (`test/`)

The Android unit-test variant has `android.jar` stubs that throw
`"not mocked"` unless `testOptions.unitTests.returnDefaultValues = true` or
Robolectric is used. To keep tests dependency-free, test **only classes that
do not touch Android statics**:

| Class | Why it is testable today | Suggested test |
| --- | --- | --- |
| `palette/registry/PaletteRouter` (after extraction, see 03 §6) | pure dispatch | fake providers with triggers `":", "@syntax", ""` |
| `logger/LogLevel` | enum only | `valueOfLevel("WARNING") == WARN`, `getLevel(null) == null` |
| `logger/model/LogModel` | pure data | constructors, `equals/hashCode`, `getID` stability |
| `util/versioning/VersionComparator` | wraps `VersionOrder` | smoke: `compare("1.0.0-alpha", "1.0.0") < 0` |
| `util/BinaryFileChecker` | delegates to `BinaryClassifier`; file IO via `java.io.File` works on JVM, but `EncodingDetector` uses juniversalchardet (pure Java) | `isBinaryFile(tempTxt)` false / `isBinaryFile(tempPngBytes)` true with `@Rule TemporaryFolder` |
| `domain/FormatDateUseCase` | needs `User` → `DeviceInfo` → Android `Context` | extract a pure constructor path (already has `FormatDateUseCase(String pattern)`); test that |

Example `LogLevel` test:

```java
package com.eup.codeopsstudio.logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class LogLevelTest {
  @Test public void labelsMatchCore() {
    assertEquals("WARNING", LogLevel.WARN.getLevel());
    assertEquals(LogLevel.ERROR, LogLevel.valueOfLevel("ERROR"));
    assertNull(LogLevel.getLevel(null));
  }
}
```

### Robolectric (optional)

If you want tests for `Logger`, `MainViewModel`, `PreferencesUtils` or the
palette dialog, add Robolectric to the catalog and `app/build.gradle`:

```toml
# gradle/libs.versions.toml
robolectric = "4.14.1"
other-robolectric = { group = "org.robolectric", name = "robolectric", version.ref = "robolectric" }
```

```groovy
// app/build.gradle
dependencies {
    testImplementation libs.other.robolectric
}
android {
    testOptions {
        unitTests {
            includeAndroidResources = true
        }
    }
}
```

Then `@RunWith(RobolectricTestRunner.class)` can drive `ILog` +
`Logger` end to end (ViewModel is testable once `Logger.attach` takes a
`ViewModelStoreOwner` — instantiate a `MainActivity` via Robolectric or use a
plain `ViewModelStore` wrapper).

---

## 3. What belongs in instrumented tests (`androidTest/`)

Keep these for things JVM tests cannot fake:

- `FileLogListener` writing to the real filesystem (uses
  `Environment.getExternalStorageDirectory()`; under instrumentation grant
  permissions or assert the fallback directory instead).
- `FileWatcherService` / `LocalServer` (real `FileObserver`, sockets).
- `PluginScanner` (PackageManager queries).
- `ZIPArchive` (zip4j extraction to app-private storage).
- `CrashActivity` layout with a real intent extra (espresso + `ActivityScenario`).

---

## 4. Tooling tests (Python, no Gradle)

`tools/` scripts are stdlib-only and can be checked in CI in a few seconds:

```yaml
# .github/workflows/build.yml — before the Gradle steps
- name: Check generated docs and tables
  run: |
    python3 tools/gen_odin_tables.py --check
    python3 tools/map_sources.py --check
```

When `tables.odin` or `docs/SOURCE_MAP.md` is stale after a code move, the
job fails with the exact command to rerun. If you prefer not to gate on
docs, keep `gen_odin_tables.py --check` only (it protects a behavioural
artifact).

---

## 5. Odin self-check

`native/selfcheck/check.odin` (new on this branch) mirrors the logic-core
tests for the native implementation:

```shell
odin run native/selfcheck        # prints "cooda_core self-checks passed"
```

It panics on the first failing check, printing `FAIL name: got …, want …`.
Run it after editing `native/odin/*.odin`; it covers classifier thresholds,
file-name helpers, version ordering, Base64/binary codecs.

---

## 6. Test hygiene rules for this repo

1. **No Android imports in `logic-core` tests** (the module will not compile
   them anyway — `java-library` has no `android.jar`).
2. **One behaviour per test name** — the existing tests use descriptive
   names (`strictPolicyHonoursFixedTextTable`); continue that style.
3. **Expected values hard-coded for small cases, computed for dates** (use
   `Instant.parse` rather than magic epoch numbers).
4. **Never assert on log timestamps** — assert on the format (regex) or pass
   a fixed `LogEntry` to `LogFormatter`.
5. **Keep the two cores in sync**: when changing a rule in `logic-core`,
   update `native/selfcheck/check.odin` in the same commit.
