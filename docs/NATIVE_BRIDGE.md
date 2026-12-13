# Native Bridge (Cooda)

## Goals

- Keep the JNI surface **thin**.
- Large data never crosses JNI; native code writes under the app-private directory and returns a short path + status.
- Clear separation so the C++ implementation can later be replaced by Odin with minimal Java changes.
- Pure-logic helpers stay free of Android framework types where possible (easier testing, OpenJDK 21 friendly).

## Package layout

```
com.eup.codeopsstudio.nativebridge
├── NativeBackend.java   // loadLibrary + raw native methods only
├── Bridge.java          // preferred facade for the rest of the app
├── ZipHeuristics.java   // pure-Java fallback (functional style)
└── (future)
    ├── PathRegistry.java
    ├── ResultPath.java
    └── FileLeases.java
```

## Communication rules (from WayDirect experience)

| Data size          | How it travels                          |
|--------------------|-----------------------------------------|
| Small (status, path, version, flags) | Direct JNI return values                |
| Large (file lists, digests, content) | Native writes file → returns path       |

## Build notes

- Today: CMake builds `libcooda_native.so` (C++23).
- Target: Odin produces the `.so` (same SONAME / JNI method names), Gradle only packages it via `jniLibs`.
- No heavy data marshaling in Java.

## Adding a new native operation

1. Add the smallest possible JNI method in `NativeBackend` (or keep it private and expose via `Bridge`).
2. Prefer returning `{status, resultPath}` instead of big strings/arrays.
3. Document the expected location under the app-private tree.
4. Provide a pure-Java fallback when the library is absent (unit tests, desktop hosts).
