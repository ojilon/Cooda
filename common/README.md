# `common/` — Shared Java Logic (Staging Area for Odin Migration)

This module holds pure-Java logic shared across `app/`, `code-editor/`, and other modules.

## Purpose

`common/` is the **staging area** for Java logic that will eventually move into `native/`
and be reimplemented in Odin. Classes here fall into three categories:

| Category | Examples | Fate |
|----------|----------|------|
| **Pure logic** (no Android types) | `ZipHeuristics`-style helpers, comparators, `FileUtil`, `EncodeUtils` | Candidate for Odin port → move to `native/bridge/` facade + Odin impl |
| **Android-dependent** (Context, View, etc.) | `ContextManager`, `ILog`, `AsyncTask`, `PreferencesUtils` | Stay in Java; retain classes/inheritance where Android framework requires it |
| **Data models** | `BaseEvent`, `BooleanResult`, `MetaDocument`, `ProjectEvent` | Stay as data carriers; consider records (Java 21+) |

## Migration guidelines

### 1. Eliminate OOP where possible

For pure-logic classes, prefer **static methods / functions** over instance methods and stateful
objects. This maps cleanly to Odin procedures:

```java
// Before (OOP style): stateful object
public class ZipChecker {
    private final Set<String> extensions;
    public ZipChecker(Set<String> ext) { this.extensions = ext; }
    public boolean isZip(String name) { ... }
}

// After (functional style): static method, no state
public final class ZipHeuristics {
    public static boolean isZipCandidate(String pathOrName, String mimeType) { ... }
}
```

### 2. Keep classes/inheritance for Android/XML parts

Classes that extend Android framework types (`Application`, `Fragment`, `View`, `Service`, etc.)
must remain as classes with inheritance. Do not force functional style on Android framework code.

### 3. Use Java 21+ features where appropriate

OpenJDK 21 enables:
- **Sequenced collections** (`List.reversed()`, etc.)
- **Pattern matching for `switch`** (preview in 21, enable carefully for Android)
- **Records** for immutable data carriers
- **String templates** (preview — use with caution on Android)

### 4. Large data never crosses JNI

When a class is ported to Odin, follow the WayDirect pattern: native writes results to files,
Java receives a path. Never pass big strings or byte arrays through JNI.

## Classes identified for eventual Odin port

The following `common/` classes are pure logic (no Android framework types) and are good
candidates for reimplementation in Odin:

- `common/util/FileUtil.java` — file operations
- `common/util/EncodeUtils.java` — encoding helpers
- `common/util/UriUtils.java` — URI manipulation
- `common/io/comparator/*` — file comparators (`NameComparator`, `DirectoryComparator`, etc.)
- `common/Archive.java` / `common/ ZIPArchive.java` — archive handling

These will be moved to `native/bridge/` as Java facades first, then the real logic will be
written in Odin under `native/odin/`.

## Original author attribution

This module originated in CodeOps Studio (https://github.com/euptron/CodeOps-Studio),
Copyright (C) 2024-2026 Etido Peter. Retained per fork obligations. Modernisation by
ojilon (https://github.com/ojilon/Cooda).
