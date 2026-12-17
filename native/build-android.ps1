# =============================================================================
# native/build-android.ps1 — Odin-based Android native build (replaces CMake)
# #
# Builds libcooda_native.so for Android ABIs using:
#   * odin build          — for all *.odin sources (Odin packages + C ABI exports)
#   * NDK clang (clang++) — for linking only (no more .cpp)
# #
# Usage (from repo root):
#   powershell -File native/build-android.ps1 -Abi "arm64-v8a"
#   powershell -File native/build-android.ps1 -Abi "arm64-v8a,armeabi-v7a,x86,x86_64"
# #
# Configuration is read from native/build-android.cfg (gitignored, local only).
# Fallback order: cfg file → environment variable → hardcoded default.
# #
# Output per ABI:
#   native/build/<abi>/libcooda_native.so
#   copied to app/src/main/jniLibs/<abi>/libcooda_native.so
# =============================================================================

param(
    [string]$Abi = "arm64-v8a,armeabi-v7a,x86_64",
    [int]$MinApi = 29,
    [string]$BuildDir = "native/build"
)

$ErrorActionPreference = "Stop"

# --------------------------------------------------
# 0. Read local config file (gitignored)
# --------------------------------------------------

function Get-CfgValue {
    param([string]$Key, [string]$Default = $null)
    $CfgFile = Join-Path $PSScriptRoot "build-android.cfg"
    if (Test-Path $CfgFile) {
        $Content = Get-Content $CfgFile
        foreach ($Line in $Content) {
            $Trimmed = $Line.Trim()
            if ($Trimmed -eq "" -or $Trimmed.StartsWith("#")) { continue }
            if ($Trimmed -match "^([^=]+)=(.*)$") {
                $Name = $Matches[1].Trim()
                $Value = $Matches[2].Trim()
                if ($Name -eq $Key) {
                    return $Value
                }
            }
        }
    }
    return $Default
}

# Resolve paths (cfg → env → hardcoded default)
$CfgOdinDir = Get-CfgValue -Key "odin_dir"
$CfgNdkDir  = Get-CfgValue -Key "ndk_dir"
$CfgSdkDir  = Get-CfgValue -Key "sdk_dir"
$CfgAbi     = Get-CfgValue -Key "abi"
$CfgMinApi  = Get-CfgValue -Key "min_api"

if ($PSBoundParameters.ContainsKey("Abi") -eq $false -and $CfgAbi) {
    $Abi = $CfgAbi
}
if ($PSBoundParameters.ContainsKey("MinApi") -eq $false -and $CfgMinApi) {
    $MinApi = [int]$CfgMinApi
}

# Parse comma-separated ABI list
$Abis = $Abi.Split(',') | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne "" }

# --------------------------------------------------
# 1. Tools
# --------------------------------------------------

$OdinCmd = Get-Command odin -ErrorAction SilentlyContinue
if (-not $OdinCmd) {
    throw "Odin compiler not found. Add odin to PATH."
}
$OdinDir = Split-Path $OdinCmd.Source -Parent
if (-not (Test-Path $OdinDir)) {
    throw "Odin directory not found: $OdinDir"
}

$Ndk = $CfgNdkDir
if (-not $Ndk) {
    $Ndk = $env:ODIN_ANDROID_NDK
}
if (-not $Ndk) {
    $Ndk = "D:\Dev\AndroidCLI\sdk\ndk\30.0.16248370"
}

if (-not (Test-Path $Ndk)) {
    throw "Android NDK not found: $Ndk. Set ndk_dir in native/build-android.cfg or ODIN_ANDROID_NDK env var."
}

$Sdk = $CfgSdkDir
if (-not $Sdk) {
    $Sdk = $env:ODIN_ANDROID_SDK
}
if (-not $Sdk) {
    $Sdk = "D:\Dev\AndroidCLI\sdk"
}

$Toolchain = Join-Path $Ndk "toolchains\llvm\prebuilt\windows-x86_64\bin"

$Clang = Join-Path $Toolchain "clang.exe"
$ClangPP = Join-Path $Toolchain "clang++.exe"

foreach ($Tool in @($Clang, $ClangPP)) {
    if (-not (Test-Path $Tool)) {
        throw "Missing NDK compiler: $Tool"
    }
}

# Odin's -subtarget:android requires these environment variables.
$env:ODIN_ANDROID_NDK = $Ndk
if (-not $env:ODIN_ANDROID_SDK -and $Sdk) {
    $env:ODIN_ANDROID_SDK = $Sdk
}

# --------------------------------------------------
# 2. Directories
# --------------------------------------------------

$Root = (Get-Location).Path
$Native = Join-Path $Root "native"

# Map ABI → (Odin target, Clang target)
function Get-AbiTargets($abi) {
    switch ($abi) {
        "arm64-v8a" { return @{ odin = "linux_arm64"; clang = "aarch64-linux-android$MinApi" } }
        "armeabi-v7a" { return @{ odin = "linux_arm32"; clang = "arm-linux-androideabi$MinApi" } }
        "x86_64" { return @{ odin = "linux_amd64"; clang = "x86_64-linux-android$MinApi" } }
        default { throw "Unsupported ABI: $abi" }
    }
}

# --------------------------------------------------
# 3. Build each ABI
# --------------------------------------------------

foreach ($SingleAbi in $Abis) {
    $targets = Get-AbiTargets -abi $SingleAbi
    $OdinTarget = $targets.odin
    $ClangTarget = $targets.clang

    $ObjDir = Join-Path $BuildDir "obj_$SingleAbi"
    $OutDir = Join-Path $BuildDir $SingleAbi

    New-Item -ItemType Directory -Force -Path $ObjDir, $OutDir | Out-Null

    $ObjDir = (Resolve-Path $ObjDir).Path
    $OutDir = (Resolve-Path $OutDir).Path

    $Output = Join-Path $OutDir "libcooda_native.so"

    # Clean previous objects
    Get-ChildItem $ObjDir -Filter "*.o" -File | Remove-Item -Force -ErrorAction SilentlyContinue

    # --------------------------------------------------
    # 3a. Odin compilation
    # --------------------------------------------------

    Write-Host "`n=== Building Odin for $SingleAbi ==="
    Write-Host "[1/3] Building Odin..."

    Push-Location $OdinDir
    try {
        $OdinArgs = @(
            "build",
            "$Native/jni",
            "-build-mode:obj",
            "-target:$OdinTarget",
            "-subtarget:android",
            "-reloc-mode:pic",
            "-no-entry-point",
            "-out:$ObjDir/cooda_native"
        )
        $OdinCmdLine = $OdinArgs -join ' '
        Write-Host "  odin $OdinCmdLine"
        cmd /c "odin $OdinCmdLine" 2>&1
    }
    finally {
        Pop-Location
    }

    if ($LASTEXITCODE -ne 0) {
        throw "Odin compilation failed for $SingleAbi."
    }

    $OdinObjects = @(
        Get-ChildItem $ObjDir -File | Where-Object { $_.Name -like "cooda_native*.o" }
    )

    if ($OdinObjects.Count -eq 0) {
        throw "Odin produced no object files for $SingleAbi."
    }

    # --------------------------------------------------
    # 3b. Link shared library
    # --------------------------------------------------

    Write-Host "[2/2] Linking shared library for $SingleAbi..."

    $Sysroot = Join-Path $Ndk "toolchains\llvm\prebuilt\windows-x86_64\sysroot"

    $ObjectPaths = $OdinObjects | ForEach-Object { $_.FullName }

    & $ClangPP `
        -shared `
        -target $ClangTarget `
        "--sysroot=$Sysroot" `
        -o $Output `
        $ObjectPaths `
        -llog `
        -landroid

    if ($LASTEXITCODE -ne 0) {
        throw "Shared library linking failed for $SingleAbi."
    }

    # --------------------------------------------------
    # 3c. Copy .so to Gradle jniLibs
    # --------------------------------------------------

    $JniLibsDir = Join-Path (Resolve-Path "app/src/main") "jniLibs/$SingleAbi"
    if (-not (Test-Path $JniLibsDir)) {
        New-Item -ItemType Directory -Force -Path $JniLibsDir | Out-Null
    }
    Get-ChildItem -Path $JniLibsDir -Filter "lib*cooda*.so" -ErrorAction SilentlyContinue | Remove-Item -Force
    $DestSo = Join-Path $JniLibsDir "libcooda_native.so"
    Copy-Item -Path $Output -Destination $DestSo -Force
    Write-Host "Copied .so to: $DestSo"
}

Write-Host "`n=================================="
Write-Host "Build successful for all ABIs: $Abis"
Write-Host "=================================="
