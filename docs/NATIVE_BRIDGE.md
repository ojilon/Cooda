# Native Bridge (Cooda)

## Goals

- Keep the JNI surface **thin**.
- Large data never crosses JNI; native code writes under the app-private directory and returns a short path + status.
- Clear separation: the Odin core (`native/odin/`) mirrors the pure logic in
  `:modules:logic-core`, and every native method has a pure-Java fallback so
  the app runs on hosts without the `.so` (unit tests, CI, ABIs not built).
- Pure-logic helpers stay free of Android framework types (easier testing,
  OpenJDK 21 friendly).

## Package layout

```
com.github.ojilon.cooda.nativebridge
├── NativeBackend.java   // loadLibrary + raw native methods + Java fallbacks
├── Bridge.java          // preferred facade for the rest of the app
├── ZipHeuristics.java   // pure-Java ZIP heuristic fallback
├── FileFacade.java      // file-name operations (native-first)
├── EncodingFacade.java  // base64 / binary / html / url (native-first)
├── ArchiveFacade.java   // archive operations (zip4j; Odin listing later)
└── (future)
    ├── PathRegistry.java
    ├── ResultPath.java
    └── FileLeases.java
```

The legacy `com.eup.codeopsstudio.nativebridge` package name is gone — the
bridge has always lived in `com.github.ojilon.cooda.nativebridge`.

### Native core (`native/`)

```
native/
├── bridge/                     Java gatekeepers (above)
├── jni/cooda_jni.odin          JNI_OnLoad + exports for NativeBackend
├── odin/
│   ├── cooda_core.odin         ZIP heuristic, file names, whitespace, archive type, version
│   ├── tables.odin             generated magic/extension tables (mirror of BinaryTables)
│   ├── classifier.odin         binary/text classifier (mirror of BinaryClassifier)
│   ├── encoding.odin           base64 / binary / hex codecs (mirror of TextCodec)
│   ├── versioning.odin         semantic version ordering (mirror of VersionOrder)
│   ├── logging.odin            native logcat logging + timestamp formatting
│   ├── logging_android.odin    logcat backend (Android targets only)
│   └── time_bridge.odin        core:time helpers
├── selfcheck/check.odin        host sanity checks (`odin run native/selfcheck`)
└── build-android.ps1           Odin objects + NDK link → app jniLibs
```

## Communication rules (from WayDirect experience)

| Data size          | How it travels                          |
|--------------------|-----------------------------------------|
| Small (status, path, version, flags) | Direct JNI return values                |
| Large (file lists, digests, content) | Native writes file → returns path       |

## JNI surface

| Java native method (`NativeBackend`) | Odin implementer |
| --- | --- |
| `nativeVersion() → String` | `cooda_core.native_version` |
| `isZipCandidateNative(String, String) → boolean` | `cooda_core.is_zip_candidate` |
| `nativeGetFileExtension(String) → String` | `cooda_core.get_file_extension` |
| `nativeGetFileNameWithoutExtension(String) → String` | `cooda_core.get_file_name_without_extension` |
| `nativeIsSpace(String) → boolean` | `cooda_core.is_space` |
| `nativeArchiveGetType() → String` | `cooda_core.archive_get_type` |
| `nativeIsBinary(byte[], int, String, boolean) → boolean` | `classifier.odin` |
| `nativeVersionCompare(String, String) → int` | `versioning.odin` |
| `nativeBase64Encode(byte[]) → String` | `encoding.odin` |
| `nativeBase64Decode(String) → byte[]` | `encoding.odin` |

Public helpers in `NativeBackend` (`isBinary`, `compareVersions`,
`base64Encode`, `base64Decode`) and `Bridge` fall back to
`com.github.ojilon.cooda.logic.*` when `NativeBackend.isAvailable()` is
false, so behaviour is identical with and without the library.

## Build notes

- `libcooda_native.so` is produced by Odin: `native/build-android.ps1`
  compiles `native/jni` (package `cooda_jni`, importing `native/odin` as
  `cooda_core`) with
  `odin build … -build-mode:obj -target:linux_arm64 -subtarget:android
  -minimum-os-version:29`, then links the object(s) with the NDK `clang++`
  (`-shared -llog -landroid`) into `native/build/<abi>/libcooda_native.so`
  and copies it to `app/src/main/jniLibs/<abi>/`.
- CMake is no longer used; `app/build.gradle` keeps only the `ndk.abiFilters`
  block (the leftover `externalNativeBuild { cmake { … } }` block can be
  deleted — see `docs/suggestions/06-build-and-ci.md`).
- Every native method has a pure-Java fallback in `:modules:logic-core`, so
  the app runs on hosts without the `.so` (unit tests, CI, ABIs not built).
- Generated data tables (`native/odin/tables.odin`) mirror
  `modules/logic-core/.../binary/BinaryTables.java`; regenerate with
  `python3 tools/gen_odin_tables.py` (CI checks `--check`).
- No heavy data marshaling in Java; a classifier sample is capped at
  `DEFAULT_SAMPLE_SIZE` (4096 bytes).

## Adding a new native operation

1. Add the pure procedure in `native/odin/<module>.odin`, with a matching
   case in `native/selfcheck/check.odin`.
2. Export it in `native/jni/cooda_jni.odin` as
   `Java_com_github_ojilon_cooda_nativebridge_NativeBackend_<method>`.
3. Declare the smallest possible `native` method in `NativeBackend`
   (private), wrap it with a public helper that falls back to
   `:modules:logic-core`, and expose it via `Bridge`.
4. Prefer returning `{status, resultPath}` instead of big strings/arrays;
   document the expected location under the app-private tree.
5. Provide/extend the pure-Java fallback and its JUnit test when the fallback
   is non-trivial.
