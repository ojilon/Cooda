# `@native/` — Odin + Java Native Bridge

This directory is the boundary between the Java/Kotlin UI layers (`app/`, `code-editor/`,
`common/`, …) and the future Odin core.

## Directory layout

```
native/
├── bridge/                 ★ Java gatekeepers only (NativeBackend, Bridge, …)
│   ├── src/main/java/com/github/ojilon/cooda/nativebridge/
│   │   ├── Bridge.java          // preferred entry point; static methods only
│   │   ├── NativeBackend.java   // JNI declarations + library loading
│   │   ├── ZipHeuristics.java   // pure-Java fallback (candidate for Odin port)
│   │   ├── FileFacade.java      // pure file-operation facade (Odin candidate)
│   │   ├── EncodingFacade.java  // pure encoding/decoding facade (Odin candidate)
│   │   └── ArchiveFacade.java   // archive operation facade (Odin candidate)
│   ├── build.gradle             // com.android.library, namespace com.github.ojilon.cooda.nativebridge
│   └── ...
├── jni/                       ← future thin C / Odin JNI glue
├── odin/                      ← future Odin packages (src written in Odin)
└── jniLibs/                   ← where Odin drops .so files (Gradle picks them up)
    └── arm64-v8a/
```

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

Classes in `common/` that are pure logic (no Android `Context`, `View`, etc.) are candidates for
reimplementation in Odin. The pattern is:

1. Identify pure-logic Java class in `common/` (e.g. `ZipHeuristics`, `FileUtil`, comparators).
2. Copy its public static methods into `native/bridge/` as a thin Java facade.
3. Implement the real logic in Odin under `native/odin/`.
4. Have the Java facade delegate to JNI (declared in `NativeBackend`).
5. Once the Odin .so is shipping, remove the Java fallback.

## JNI surface rules

- JNI carries only: `boolean`, `int`, `long`, `String` (short), `byte[]` (tiny).
- Large payloads: native writes a file under `cache/cooda/results/...`; Java gets the path back.
- Keep `NativeBackend` thin. All orchestration in `Bridge`.
