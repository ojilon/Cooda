# 02 — Java bugs and cleanup in untouched files

Small, independent fixes. Each item lists the file, the problem, and a
snippet that can be applied as-is. None of these were changed on the branch
yet (the last section lists what *was* changed so it is not repeated).

---

## 1. `User` builds `new Locale(lang, lang)` — country is the language

`app/src/main/java/com/eup/codeopsstudio/models/user/User.java:98` and `:140`
(both in `newInstance` / bundle restore):

```java
var userPreferredLocale = new Locale(info.getLocaleLanguage(), info.getLocaleLanguage());
```

`DeviceInfo.getLocaleLanguage()` returns e.g. `"en"`, so the country becomes
`"en"` (invalid) instead of `"NG"`/`"US"`. `DeviceInfo` already carries
`getLocaleCountry()`. Proposed:

```java
String language = info.getLocaleLanguage();
String country = info.getLocaleCountry();
var userPreferredLocale = country == null || country.isEmpty()
    ? Locale.forLanguageTag(language)
    : new Locale(language, country);
```

(`Locale.forLanguageTag("en")` is the canonical way; `new Locale(lang, "")`
works too but is deprecated on newer JDKs.) Also check `DeviceInfo:95`
(`this.locale = new Locale(localeLanguage)`) — that one is correct.

> Note for `FormatDateUseCase`: the user's `preferredLocale` is now passed to
> `DateFormats`, so with a corrected country the month names render for the
> device's real regional variant.

---

## 2. `UriUtils.writeStringToDocument` uses an invalid mode `" w"`

`common/src/main/java/com/github/ojilon/cooda/common/util/UriUtils.java:301`:

```java
String mode = (append) ? "wa" : " w";
```

`ContentResolver.openOutputStream(uri, mode)` accepts `"w"`, `"wa"`, `"rw"`,
`"rwt"` — **not** `" w"` (leading space throws `IllegalArgumentException` on
newer Android). Change to:

```java
String mode = append ? "wa" : "w";
```

While there: `canWrite(Uri, Context)` is an instance method while every other
helper is `static`; make it `public static boolean canWrite(...)` for
consistency (no callers use it as an instance method — verify with
`grep -rn "\.canWrite(" app common` before changing).

---

## 3. `User.getPreferredLocale()` consumers

After fixing §1, `new Locale(lang, country)` is only valid for 2-letter
language and country codes. Guard against lowercase/odd values:

```java
private static Locale localeOf(@Nullable String language, @Nullable String country) {
    if (language == null || language.isEmpty()) {
        return Locale.getDefault();
    }
    if (country == null || country.length() != 2) {
        return Locale.forLanguageTag(language);
    }
    return Locale.forLanguageTag(language + "-" + country.toUpperCase(Locale.ROOT));
}
```

---

## 4. `CrashActivity` extras + padding (also listed in 01 §5)

`app/src/main/java/com/eup/codeopsstudio/ui/debug/CrashActivity.java`:

```java
String trace = java.util.Objects.toString(getIntent().getStringExtra("error"),
    "(no stack trace)");
String error = getString(R.string.msg_app_crashed) + Constants.NEXT_LINE.repeat(2)
    + getString(R.string.msg_crash_report) + ":" + Constants.NEXT_LINE
    + getString(R.string.app_version) + ":" + Wizard.getAppVersionName(this)
    + Constants.NEXT_LINE + getString(R.string.stacktrace) + ":" + Constants.NEXT_LINE
    + trace + Constants.NEXT_LINE;
```

Drop the trailing `repeat(4)` (or replace it with bottom padding on
`binding.result`).

---

## 5. `e.printStackTrace()` → structured logging

Remaining raw prints found by `tools/map_sources.py` (`raw stack trace` flag):

| File | Line | Fix |
| --- | --- | --- |
| `app/.../plugin/PluginScanner.java` | 202 | `ILog.warning(TAG, "Interrupted while waiting for connection", e);` then `Thread.currentThread().interrupt();` |
| `app/.../plugin/connection/lsp/LSPConnectionProvider.java` | 76, 86, 96 | `ILog.error(TAG, "getInputStream failed", e)` etc. |
| `app/.../util/ThemeExporter.java` | 120 | `ILog.error(TAG, "Failed to export theme", e)` and use try-with-resources for the writer |

Pattern to apply everywhere:

```java
} catch (IOException e) {
  ILog.error(TAG, "Failed to export theme", e);
}
```

`ILog.error(tag, msg, throwable)` now records the full cause chain with the
caller origin, so no information is lost.

---

## 6. `LocalSync` (backup/restore preferences)

`common/src/main/java/com/github/ojilon/cooda/common/sync/LocalSync.java` is a
working but minimal implementation. Two concrete issues to fix when you pick
it up:

1. `restore(...)` writes each key with `prefs.edit().putXxx(key, value)`
   individually and calls `apply()` in the loop. Collect into one editor:

```java
SharedPreferences.Editor editor = prefs.edit();
for (Map.Entry<String, ?> entry : cues.entrySet()) {
    String key = entry.getKey();
    Object value = entry.getValue();
    if (value instanceof String s) editor.putString(key, s);
    else if (value instanceof Integer i) editor.putInt(key, i);
    else if (value instanceof Long l) editor.putLong(key, l);
    else if (value instanceof Float f) editor.putFloat(key, f);
    else if (value instanceof Boolean b) editor.putBoolean(key, b);
    else if (value instanceof Set<?> set) {
        @SuppressWarnings("unchecked")
        Set<String> strings = (Set<String>) set;
        editor.putStringSet(key, new HashSet<>(strings));
    }
}
editor.apply();
return prefs;
```

2. `backup()` returns `Collections.unmodifiableMap(cache)`, which contains
   live `Set<String>` values from `getAll()`. Copy the sets so later edits
   don't mutate the snapshot (`new HashSet<>((Set<String>) value)`).

3. `Sync` / `LocalSync` live under `common.sync` now; if they are only ever
   used from `:app` (check with `grep -rn "LocalSync\|Sync " app`), consider
   moving the implementation into the app's settings screen and keeping only
   the interface in `:common` (or deleting both if unused).

---

## 7. `FileUriMediator` TODO

`common/.../util/FileUriMediator.java:222` is marked `// TODO: Handle Storage
access provider path instead`. If the branch is reachable on Android 11+
(SAF), document the current behaviour in the Javadoc and add a
`DocumentsContract.isDocumentUri(context, uri)` guard before proceeding. A
safe minimal change:

```java
if (DocumentsContract.isDocumentUri(context, uri)) {
    // Existing tree-document handling above covers this; the legacy path
    // fallback only applies to file:// URIs.
    return null;
}
```

(Confirm with the code around line 222 before applying; do not change
behaviour for `file://` URIs.)

---

## 8. `User.getPreferredDateFormat()` can be null

`User.java:75` returns the raw constructor value. `newInstance()` passes
`Constants.DEFAULT_DATE_FORMAT` (`"EEE, dd-MMM-yyyy HH:mm:ss"`) and
`newInstance(Constants.API_RESPONSE_DATE_FORMAT)` passes a real pattern, but
the bundle-restore constructor can receive `null` from an old preference —
and `DateFormats.formatter(null, …)` throws `NullPointerException`. Guard it:

```java
public String getPreferredDateFormat() {
    return preferredDateFormat == null || preferredDateFormat.isBlank()
        ? Constants.DEFAULT_DATE_FORMAT
        : preferredDateFormat;
}
```

Also `User.java:83` (`TODO: implement multi-language functionality`) notes
that `getPreferredLocale()` should follow the selected human language. Today
it is built from the device locale; once an in-app language picker exists,
store it in preferences and return `Locale.forLanguageTag(pref)` here.

---

## 9. `app/build.gradle` — leftover CMake block

`app/build.gradle` still declares `externalNativeBuild { cmake { ... } }`
inside `defaultConfig` while the CMake project was removed ("CMake/
externalNativeBuild removed — Odin replaces C++ JNI layer", line 123). It is
harmless only while no `CMakeLists.txt` exists. Delete both blocks:

```groovy
        // JNI: ABI filters for libcooda_native (built by native/build-android.ps1)
        ndk {
            abiFilters 'armeabi-v7a', 'arm64-v8a', 'x86', 'x86_64'
        }
```

and remove

```groovy
        externalNativeBuild {
            cmake {
                cppFlags '-std=c++23'
                arguments '-DANDROID_STL=c++_shared'
            }
        }
```

Update `docs/NATIVE_BRIDGE.md` "Build notes" (says "Today: CMake builds
`libcooda_native.so` (C++23)") — the replacement text is in
[`05-odin-native-roadmap.md`](05-odin-native-roadmap.md) §6.

---

## 10. `PluginScanner` plugin-system version TODO

`app/.../plugin/PluginScanner.java:119` returns a hard-coded plugin system
version. The app already has `com.github.ojilon.cooda.logic.versioning.VersionOrder`
for comparing version strings; for the scanner, reading `versionName` from
the plugin package `PackageInfo` and comparing with `VersionOrder` is enough
if the TODO is about upgrade detection. Leave the return type as-is until
the plugin manager API is designed.

---

## 11. `Wizard` utility growth

`Wizard` is a god-utility (device info, app version, user id, time). The pure
parts can move to logic-core later:

- `Wizard.isEmpty(CharSequence)` → `FileNames.isBlank(String)` (null-safe
  adapter).
- any `getTime()` helper → `DateFormats.format(System.currentTimeMillis(), …)`.

Not urgent; do it only when touching `Wizard` for another reason.

---

## Already fixed on this branch (do not redo)

- `FormatDateUseCase` time-zone-from-pattern bug and `SimpleDateFormat`
  thread-safety → `DateFormats`.
- `Logger.e` dropping stack traces → `formatError` + `StackTraces`.
- `ILog` dropping WARN/ERROR in release builds → `LogGate`.
- `FileUtil.getFileExtension` / `getFileNameWithoutExtension` /
  `findFreeFileName` / `isSpace` → `FileNames` (unit-tested, one behaviour
  change: `findFreeFileName` starts at `" (2)"`, matching the old code — the
  `" (1)"` in the old Javadoc was never implemented).
- `FileManager.isValidTextFile` `i <= len` `ArrayIndexOutOfBoundsException`
  → `FileNames.isValidTextFile`.
- `BinaryFileChecker` text-extension `msg_` prefix, `setAggressiveness`
  validation, whole-buffer scan, per-byte charset allocation →
  `BinaryClassifier` (the app facade passes `EncodingDetector` as the
  `CharsetProbe`).
- Duplicate `com.eup.codeopsstudio.common` package deleted; all imports
  repointed to `com.github.ojilon.cooda.common`.
- `CommandTrie` empty stub → `CommandIndex`.
- `VersionComparator` / `ReleaseType` → `VersionOrder` / `ReleaseStage`.
