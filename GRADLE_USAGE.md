# Gradle Usage Guide — CodeOps Studio

This project uses **Gradle** as its build tool. Two entry points exist:

- `gradlew` / `gradlew.bat` — the Gradle Wrapper (downloads a Gradle distribution automatically if missing).
- `gradle` — an already-installed Gradle on your machine (used directly from PATH).

> **Note:** Do **not** run a Gradle build unless you are ready for network/dependency resolution. This guide explains how to run builds, reuse caches, and avoid unwanted downloads.

---

## Prerequisites (already configured)

| Setting | Value | Where |
|---|---|---|
| Gradle version | **9.9.3** | `gradle/wrapper/gradle-wrapper.properties` |
| Java / JDK | **21.0.13.1** (Eclipse Adoptium) | `JAVA_HOME = D:\Dev\Java` |
| Gradle user home / cache | **`D:\Dev\.gradle`** | `GRADLE_USER_HOME = D:\Dev\.gradle` |
| Gradle binary (direct) | `D:\Dev\AndroidCLI\gradle\bin\gradle.bat` | On `PATH` (ahead of other Gradle installs) |

**Why `D:\Dev\.gradle`?**  
That folder already contains your dependency cache (`caches/modules-2`), version-specific caches (`caches/9.9.3`, `caches/8.14.5`), and the build cache (`caches/build-cache-1`). Pointing `GRADLE_USER_HOME` there reuses everything you downloaded before instead of re-downloading.

---

## Option A: Run the installed Gradle directly (`gradle`) — Recommended

Use this for day-to-day builds. It bypasses the wrapper, so **no wrapper distribution download** is attempted.

### In PowerShell (regular user terminal)
```powershell
# Confirm Gradle 9.9.3 + JDK 21 (does NOT run a build)
gradle --version

# Run a build (reuses cache from D:\Dev\.gradle)
gradle build

# Build a single module
gradle :app:build

# Clean build outputs (wipes build/ folders — use sparingly)
gradle clean
gradle clean build
```

### In Command Prompt (cmd.exe)
```cmd
gradle --version
gradle build
gradle :app:build
```

**Environment variables must be set** (Machine scope) so every new terminal picks them up automatically:
- `GRADLE_USER_HOME = D:\Dev\.gradle`
- `JAVA_HOME = D:\Dev\Java`
- `PATH` includes `D:\Dev\AndroidCLI\gradle\bin` at the front

See the **Admin Setup** section below if these are not yet permanent.

---

## Option B: Run the Gradle Wrapper (`gradlew` / `gradlew.bat`)

The wrapper is pinned to **Gradle 9.9.3** in `gradle/wrapper/gradle-wrapper.properties`.

### The catch
The wrapper downloads a Gradle distribution if it is not already staged in the wrapper dists cache (`D:\Dev\.gradle\wrapper\dists\gradle-9.9.3-bin\...`).  
Currently **only** Gradle 8.14.5 is fully staged locally. Gradle 9.9.3 is **not** staged, so running `gradlew` may trigger a download of `gradle-9.9.3-bin.zip`.

### Use `gradlew` only when you want the exact wrapper version
```powershell
# PowerShell
./gradlew --version
./gradlew build
./gradlew :app:build
```

```cmd
:: Command Prompt
gradlew --version
gradlew build
gradlew :app:build
```

### To avoid downloads with `gradlew`
Stage the full Gradle 9.9.3 distribution manually into:
```
D:\Dev\.gradle\wrapper\dists\gradle-9.9.3-bin\<hash-folder>\gradle-9.9.3\
```
Until then, prefer **Option A** (`gradle` directly).

---

## Admin Setup: Make environment variables permanent

Run once in **PowerShell as Administrator**:

```powershell
# 1. Point Gradle at your existing cache
[Environment]::SetEnvironmentVariable("GRADLE_USER_HOME", "D:\Dev\.gradle", "Machine")

# 2. Use JDK 21
[Environment]::SetEnvironmentVariable("JAVA_HOME", "D:\Dev\Java", "Machine")

# 3. Put installed Gradle 9.9.3 ahead of anything else on PATH
$gradleBin = "D:\Dev\AndroidCLI\gradle\bin"
$machinePath = [Environment]::GetEnvironmentVariable("PATH", "Machine")
if (-not $machinePath) { $machinePath = "" }
$parts = ($machinePath -split ';' | Where-Object { $_ -ne '' } | Where-Object { $_ -ne $gradleBin })
$newPath = $gradleBin + ';' + ($parts -join ';')
[Environment]::SetEnvironmentVariable("PATH", $newPath, "Machine")
```

**Important:** Machine-scope changes take effect only in a **new** terminal session (or after logoff/reboot). Close your admin PowerShell and open a fresh one to verify:

```powershell
echo $env:GRADLE_USER_HOME
echo $env:JAVA_HOME
(Get-Command gradle).Source
gradle --version   # expect Gradle 9.9.3, JVM 21
```

---

## Reusing the existing cache (no re-downloads)

Gradle will automatically resolve dependencies from `D:\Dev\.gradle\caches\modules-2`. To maximize cache hits:

| Do ✅ | Don't ❌ |
|---|---|
| Run `gradle build` normally | Run `gradle clean` before every build (wipes outputs) |
| Let Gradle resolve from cache | Pass `--refresh-dependencies` (forces re-download) |
| Use `GRADLE_USER_HOME=D:\Dev\.gradle` | Point to an empty or different Gradle user home |
| Run `gradle :module:task` for single modules | Delete `D:\Dev\.gradle\caches` unless you intend a clean slate |

---

## Quick reference

| Goal | Command |
|---|---|
| Check Gradle + Java versions | `gradle --version` |
| Build whole project | `gradle build` |
| Build one module | `gradle :app:build` |
| Clean outputs | `gradle clean` |
| Clean + build | `gradle clean build` |
| Wrapper version check | `./gradlew --version` |
| Wrapper build | `./gradlew build` |
