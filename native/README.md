# `@native/` — Odin + Java Native Bridge

This directory is the boundary between the Java/Kotlin UI layers (`app/`, `code-editor/`,
`common/`, …) and the future Odin core.

## Directory layout

```
native/
├── bridge/                 ★ Java gatekeepers only (NativeBackend, Bridge, …)
│   ├── src/main/java/com/github/ojilon/cooda/nativebridge/
│   │   ├── Bridge.java          // preferred entry point; static methods only
│   │   ├── NativeBackend.java   // JNI declarations + library loading + Java fallbacks
│   │   ├── ZipHeuristics.java   // pure-Java fallback (functional style)
│   │   ├── FileFacade.java      // file-name operations (native-first)
│   │   ├── EncodingFacade.java  // encoding/decoding facade (native-first)
│   │   └── ArchiveFacade.java   // archive operation facade (zip4j)
│   ├── build.gradle             // com.android.library, namespace com.github.ojilon.cooda.nativebridge
│   └── ...
├── jni/cooda_jni.odin         ← thin Odin JNI glue (JNI_OnLoad + exports)
├── odin/                      ← Odin core package `cooda_core`:
│   │                            cooda_core, tables (generated), classifier,
│   │                            encoding, versioning, logging(+android), time_bridge
├── selfcheck/check.odin       ← host-side checks (`odin run native/selfcheck`)
├── build-android.ps1          ← odin build -build-mode:obj + NDK clang++ link
└── build/                     ← intermediate objects + libcooda_native.so (gitignored)
```

The built `libcooda_native.so` is copied by `build-android.ps1` to
`app/src/main/jniLibs/<abi>/` for Gradle packaging.

## Rules (enforced by convention)

1. **Only `native/bridge` may contain `NativeBackend`, `Bridge`, and related gatekeeper classes.**
2. **Every other module that needs native capabilities depends on `:native:bridge`** and talks only
   through `Bridge` (never `NativeBackend` directly).
3. **No `nativebridge` package is allowed inside `app/` or `code-editor/`** — those modules must
   import from `com.github.ojilon.cooda.nativebridge`.
4. **Large data never crosses JNI.** File-backed results only: native writes to the app-private
   tree, Java receives a path (WayDirect pattern).

## Package naming

The bridge uses `com.github.ojilon.cooda.nativebridge`, replacing the legacy `com.eup.codeopsstudio`
namespace from the original CodeOps Studio fork. Original author attribution (Etido Peter,
`euptron@gmail.com`) is retained in copyright headers — this repo is a fork of
`euptron/CodeOps-Studio`.

## Java → Odin migration path

Pure logic lives in `:modules:logic-core` (no Android types) and is mirrored in
Odin under `native/odin/`. The pattern is:

1. Implement the rule in `modules/logic-core` with a JUnit test.
2. Mirror it in `native/odin/<module>.odin`; add a case to
   `native/selfcheck/check.odin`.
3. Export a JNI wrapper in `native/jni/cooda_jni.odin`.
4. Declare the native in `NativeBackend` and keep a public helper that falls
   back to logic-core (so the app works without the `.so`).
5. Surface it through `Bridge`.

Already mirrored: binary tables/classifier, Base64/binary codecs, semantic
version order, log timestamp formatting, file-name helpers. Next candidates
(`slice.odin`, `filenames.odin`, archive listing) are described in
`docs/suggestions/05-odin-native-roadmap.md`.

## JNI surface rules

- JNI carries only: `boolean`, `int`, `long`, `String` (short), `byte[]` (tiny).
- Large payloads: native writes a file under `cache/cooda/results/...`; Java gets the path back.
- Keep `NativeBackend` thin. All orchestration in `Bridge`.
