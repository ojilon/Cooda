# Gradle Usage Guide — CodeOps Studio

This project uses **Gradle** as its build tool. Two entry points exist:

- `gradlew` / `gradlew.bat` — the Gradle Wrapper (downloads a Gradle distribution automatically if missing).
- `gradle` — an already-installed Gradle on your machine (used directly from PATH).

> **Note:** Do **not** run a Gradle build unless you are ready for network/dependency resolution. This guide explains how to run builds, reuse caches, and avoid unwanted downloads.

---

## Project configuration (already set)

| Setting | Value | File |
|---|---|---|
| Gradle version | **9.9.3** | `gradle/wrapper/gradle-wrapper.properties` |
| Minimum Java | **JDK 21** (source/target compatibility is 21) | `JAVA_HOME` environment variable |
| Gradle user home / cache | Your existing Gradle cache directory | `GRADLE_USER_HOME` environment variable |

The wrapper is pinned to Gradle 9.9.3 in `gradle/wrapper/gradle-wrapper.properties`:

```properties
distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.3-bin.zip
```

---

## Before you run anything

Set these environment variables so Gradle uses the right JDK and reuses your existing dependency cache instead of re-downloading everything.

| Variable | What to set | Example |
|---|---|---|
| `JAVA_HOME` | Path to your JDK 21 installation | `D:\Dev\Java` |
| `GRADLE_USER_HOME` | Path to your existing Gradle cache folder | `D:\Dev\.gradle` |
| `PATH` | Add your Gradle `bin` folder to the front | `D:\Dev\AndroidCLI\gradle\bin` |

> Replace the examples above with the paths on **your** machine.

### Verify (does NOT run a build)
```powershell
# PowerShell
gradle --version
(Get-Command gradle).Source
```
```cmd
:: Command Prompt
gradle --version
where gradle
```
You should see **Gradle 9.9.3** and a JVM of **17 or higher** (e.g. 21).

---

## Option A: Run the installed Gradle directly (`gradle`) — Recommended

Use this for day-to-day builds. It bypasses the wrapper, so **no wrapper distribution download** is attempted.

### PowerShell
```powershell
gradle --version
gradle build
gradle :app:build
gradle clean build
```

### Command Prompt (cmd.exe)
```cmd
gradle --version
gradle build
gradle :app:build
gradle clean build
```

### Bash / Git Bash / WSL
```bash
gradle --version
gradle build
gradle :app:build
gradle clean build
```

**Why this option:** `gradle` points to an installation you already have. It will not try to download `gradle-9.4.1-bin.zip` or `gradle-9.9.3-bin.zip`.

---

## Option B: Run the Gradle Wrapper (`gradlew` / `gradlew.bat`)

The wrapper enforces the exact Gradle version declared in `gradle-wrapper.properties` (currently 9.9.3).

### PowerShell
```powershell
./gradlew --version
./gradlew build
./gradlew :app:build
```

### Command Prompt (cmd.exe)
```cmd
gradlew --version
gradlew build
gradlew :app:build
```

### The catch
If the Gradle 9.9.3 distribution is not already cached locally, `gradlew` will attempt to download it from the internet.  
To avoid that, prefer **Option A** (`gradle` directly), or manually stage the full Gradle 9.9.3 distribution into your wrapper dists folder:

```
<GRADLE_USER_HOME>/wrapper/dists/gradle-9.9.3-bin/<hash-folder>/gradle-9.9.3/
```

---

## Admin setup: make environment variables permanent

Run once in **PowerShell as Administrator**. Replace the placeholder paths with your own.

```powershell
# 1. Point Gradle at your existing cache folder
$gradleUserHome = "<YOUR_GRADLE_CACHE_PATH>"   # e.g. D:\Dev\.gradle
[Environment]::SetEnvironmentVariable("GRADLE_USER_HOME", $gradleUserHome, "Machine")

# 2. Use JDK 21
$javaHome = "<YOUR_JAVA_HOME>"                 # e.g. D:\Dev\Java
[Environment]::SetEnvironmentVariable("JAVA_HOME", $javaHome, "Machine")

# 3. Put your Gradle bin folder at the front of PATH
$gradleBin = "<YOUR_GRADLE_BIN_PATH>"          # e.g. D:\Dev\AndroidCLI\gradle\bin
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
gradle --version
```

---

## Reusing the existing cache (avoid re-downloads)

Gradle stores downloaded dependencies and build outputs under `GRADLE_USER_HOME`. To maximize cache hits:

| Do ✅ | Don't ❌ |
|---|---|
| Run `gradle build` normally | Run `gradle clean` before every build (wipes `build/` outputs) |
| Let Gradle resolve from `<GRADLE_USER_HOME>/caches/modules-2` | Pass `--refresh-dependencies` (forces re-download) |
| Set `GRADLE_USER_HOME` to your existing cache folder | Point to an empty or different Gradle user home |
| Run `gradle :module:task` for a single module | Delete `<GRADLE_USER_HOME>/caches` unless you want a clean slate |

Typical cache layout (illustrative):

```
<GRADLE_USER_HOME>/
├── caches/
│   ├── modules-2/          # downloaded dependency jars
│   ├── build-cache-1/      # build output cache
│   ├── 9.9.3/              # version-specific caches for Gradle 9.9.3
│   └── 8.14.5/             # leftover from an older Gradle 8.x build
└── wrapper/
    └── dists/
        └── gradle-9.9.3-bin/   # (only if you stage the wrapper dist manually)
```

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

---

## Adapting this guide to another machine

1. Install **Gradle 9.9.3** (or confirm it is already installed).
2. Install **JDK 21** (required by `sourceCompatibility`/`targetCompatibility = 21`).
3. Set `JAVA_HOME` to your JDK installation.
4. Set `GRADLE_USER_HOME` to the folder that already holds your dependency cache (if you built this project before with Gradle 8.x, that folder already exists).
5. Add your Gradle `bin` directory to `PATH` ahead of other Gradle installations.
6. Open a **new** terminal and run `gradle --version`.
