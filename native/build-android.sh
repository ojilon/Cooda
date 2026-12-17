#!/usr/bin/env bash
# =============================================================================
# native/build-android.sh — Odin-based Android native build (Linux/macOS)
#
# Mirrors native/build-android.ps1 (Windows). Builds libcooda_native.so for
# Android ABIs using Odin object generation + NDK clang++ for linking.
#
# Usage (from repo root):
#   ./native/build-android.sh
#   ABI="arm64-v8a" ./native/build-android.sh
#
# Environment variables:
#   ABI               comma-separated ABIs (default: arm64-v8a,armeabi-v7a,x86_64)
#   MIN_API           Android API level (default: 29)
#   BUILD_DIR         intermediate output dir (default: native/build)
#   ODIN_BIN          path to odin executable (default: odin on PATH)
#   ODIN_ANDROID_NDK  Android NDK root (fallback: ANDROID_NDK_HOME/ANDROID_NDK_ROOT)
#   ANDROID_HOME      Android SDK root, used to auto-detect an NDK if unset
#
# Output per ABI:
#   native/build/<abi>/libcooda_native.so
#   app/src/main/jniLibs/<abi>/libcooda_native.so
# =============================================================================
set -euo pipefail

ABIS="${ABI:-arm64-v8a,armeabi-v7a,x86_64}"
MIN_API="${MIN_API:-29}"
BUILD_DIR="${BUILD_DIR:-native/build}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
NATIVE="$ROOT/native"

# --------------------------------------------------
# 1. Tools
# --------------------------------------------------

ODIN_BIN="${ODIN_BIN:-$(command -v odin || true)}"
if [[ -z "$ODIN_BIN" || ! -x "$ODIN_BIN" ]]; then
  echo "Odin compiler not found. Install Odin and add it to PATH (or set ODIN_BIN)." >&2
  exit 1
fi
ODIN_DIR="$(cd "$(dirname "$ODIN_BIN")" && pwd)"
ODIN_BIN="$ODIN_DIR/$(basename "$ODIN_BIN")"

NDK="${ODIN_ANDROID_NDK:-${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}}"
if [[ -z "$NDK" ]]; then
  SDK="${ODIN_ANDROID_SDK:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}}"
  if [[ -n "$SDK" && -d "$SDK/ndk" ]]; then
    NDK="$(find "$SDK/ndk" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
  fi
fi
if [[ -z "$NDK" || ! -d "$NDK" ]]; then
  echo "Android NDK not found. Set ODIN_ANDROID_NDK or ANDROID_NDK_HOME." >&2
  exit 1
fi

case "$(uname -s)" in
  Linux*) HOST_TAG="linux-x86_64" ;;
  Darwin*) HOST_TAG="darwin-x86_64" ;;
  *)
    echo "Unsupported host OS: $(uname -s)" >&2
    exit 1
    ;;
esac

TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/$HOST_TAG/bin"
CLANG_PP="$TOOLCHAIN/clang++"
SYSROOT="$NDK/toolchains/llvm/prebuilt/$HOST_TAG/sysroot"
if [[ ! -x "$CLANG_PP" ]]; then
  echo "Missing NDK compiler: $CLANG_PP" >&2
  exit 1
fi

# Odin's -subtarget:android requires these environment variables.
export ODIN_ANDROID_NDK="$NDK"
if [[ -z "${ODIN_ANDROID_SDK:-}" ]]; then
  SDK="${ODIN_ANDROID_SDK:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}}"
  if [[ -n "$SDK" ]]; then
    export ODIN_ANDROID_SDK="$SDK"
  fi
fi

cd "$ROOT"

# --------------------------------------------------
# 2. Build each ABI
# --------------------------------------------------

ABI_LIST=()
IFS=',' read -r -a RAW_ABIS <<< "$ABIS"
for raw_abi in "${RAW_ABIS[@]}"; do
  abi="$(echo "$raw_abi" | tr -d '[:space:]')"
  if [[ -n "$abi" ]]; then
    ABI_LIST+=("$abi")
  fi
done
if [[ ${#ABI_LIST[@]} -eq 0 ]]; then
  echo "No ABIs specified." >&2
  exit 1
fi

for abi in "${ABI_LIST[@]}"; do
  case "$abi" in
    arm64-v8a)
      ODIN_TARGET="linux_arm64"
      CLANG_TARGET="aarch64-linux-android${MIN_API}"
      ;;
    armeabi-v7a)
      ODIN_TARGET="linux_arm32"
      CLANG_TARGET="arm-linux-androideabi${MIN_API}"
      ;;
    x86_64)
      ODIN_TARGET="linux_amd64"
      CLANG_TARGET="x86_64-linux-android${MIN_API}"
      ;;
    *)
      echo "Unsupported ABI: $abi" >&2
      exit 1
      ;;
  esac

  OBJ_DIR="$BUILD_DIR/obj_$abi"
  OUT_DIR="$BUILD_DIR/$abi"
  mkdir -p "$OBJ_DIR" "$OUT_DIR"
  OBJ_DIR="$(cd "$OBJ_DIR" && pwd)"
  OUT_DIR="$(cd "$OUT_DIR" && pwd)"
  OUTPUT="$OUT_DIR/libcooda_native.so"

  rm -f "$OBJ_DIR"/*.o

  # ----------------------------------------------
  # 2a. Odin compilation
  # ----------------------------------------------

  echo ""
  echo "=== Building Odin for $abi ==="
  echo "[1/2] Building Odin..."

  (
    cd "$ODIN_DIR"
    "$ODIN_BIN" build "$NATIVE/jni" \
      -build-mode:obj \
      "-target:$ODIN_TARGET" \
      -subtarget:android \
      -reloc-mode:pic \
      -no-entry-point \
      "-out:$OBJ_DIR/cooda_native"
  )

  OBJECTS=()
  for obj in "$OBJ_DIR"/cooda_native*.o; do
    if [[ -f "$obj" ]]; then
      OBJECTS+=("$obj")
    fi
  done
  if [[ ${#OBJECTS[@]} -eq 0 ]]; then
    echo "Odin produced no object files for $abi." >&2
    exit 1
  fi

  # ----------------------------------------------
  # 2b. Link shared library
  # ----------------------------------------------

  echo "[2/2] Linking shared library for $abi..."
  "$CLANG_PP" -shared \
    -target "$CLANG_TARGET" \
    "--sysroot=$SYSROOT" \
    -o "$OUTPUT" \
    "${OBJECTS[@]}" \
    -llog \
    -landroid

  # ----------------------------------------------
  # 2c. Copy .so to Gradle jniLibs
  # ----------------------------------------------

  JNI_LIBS_DIR="$ROOT/app/src/main/jniLibs/$abi"
  mkdir -p "$JNI_LIBS_DIR"
  rm -f "$JNI_LIBS_DIR"/lib*cooda*.so
  cp "$OUTPUT" "$JNI_LIBS_DIR/libcooda_native.so"
  echo "Copied .so to: $JNI_LIBS_DIR/libcooda_native.so"
done

echo ""
echo "=================================="
echo "Build successful for all ABIs: $ABIS"
echo "=================================="
