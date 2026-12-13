# `common/` — Shared Android and Java Logic

This module contains shared code used by `app/`, `code-editor/`, and other modules. It is not a blanket staging area for an Odin rewrite: responsibilities stay in the language and layer that fit them.

## Responsibility boundaries

| Code | Keep it here / move it to | Notes |
|------|----------------------------|-------|
| Android framework code (`Context`, `View`, services, listeners) | Java in the Android modules | Android lifecycle and framework integrations remain Java. |
| File, archive, and other I/O | Java | These operations rely on platform APIs and should not be routed through JNI. |
| Small, pure computations | Java or the native bridge/Odin when implemented | Keep JNI inputs and outputs small; add Odin routes only for logic that has a working implementation and tests. |
| Data models | Java | Keep public data contracts stable; use records only where Android/toolchain compatibility is verified. |

## Native migration status

The Odin/JNI bridge is incremental, not a goal to migrate every `common/` class. Android and archive I/O remain on the Java side. Java fallbacks remain in place for encoding operations until their Odin JNI routes are implemented and verified. Do not remove a fallback just because a native facade exists.

Before routing additional logic through JNI:

1. Confirm it is pure computation and does not perform Android or filesystem I/O.
2. Implement and test the Odin operation and its JNI entry point.
3. Keep the Java-facing API and fallback behavior safe when the native library is unavailable.
4. Exercise both native-available and fallback paths before removing any duplicate implementation.

Large payloads should not cross JNI. Prefer file-backed results where an operation genuinely produces large data, and keep file creation, permissions, and lifecycle management in Java.

## Original author attribution

This module originated in CodeOps Studio (https://github.com/euptron/CodeOps-Studio), Copyright (C) 2024-2026 Etido Peter. Retained per fork obligations. Modernisation by ojilon (https://github.com/ojilon/Cooda).
