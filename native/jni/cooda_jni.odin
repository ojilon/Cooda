// =============================================================================
// native/jni/cooda_jni.odin — Odin JNI layer (replaces cooda_native.cpp)
//
// Uses the official Odin Android bindings instead of hand-written C + <jni.h>:
//
//   * core:sys/android/jni.odin   — JNI types (JNIEnv, jstring, jint, ...)
//   * core:sys/android/jni_env.odin — jni_env(), jni_set_vm(), jni_take_exception()
//   * vendor:android/java/java.odin — string_from(), string_to(), delete_local(), ...
//
// Exported symbols match NativeBackend.java's native method names:
//   Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeVersion
//   Java_com_github_ojilon_cooda_nativebridge_NativeBackend_isZipCandidateNative
//
// These are called directly by the JVM via JNI, exactly like the old C++ trampoline.
// =============================================================================

package cooda_jni

import "base:runtime"
import "core:c"
import "core:strings"

import android "core:sys/android"
import java "vendor:android/java"

import cooda_core "../odin"

// ---------------------------------------------------------------------------
// JNI_OnLoad — called by the VM when the library loads.
// Sets the process JavaVM so android.jni_env() works on any thread.
// ---------------------------------------------------------------------------
@(export)
JNI_OnLoad :: proc "c" (vm: ^android.JavaVM, reserved: rawptr) -> android.jint {
    context = runtime.default_context()
    android.jni_set_vm(vm)
    return android.JNI_VERSION_1_6
}

// ---------------------------------------------------------------------------
// Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeVersion
//   native String nativeVersion()
// ---------------------------------------------------------------------------
@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeVersion :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    version := cooda_core.native_version()
    result, exc := java.string_from(version)
    if exc != nil {
        java.delete_local(exc)
        empty, exc2 := java.string_from("cooda_native/unavailable")
        if exc2 != nil {
            java.delete_local(exc2)
        }
        return empty
    }
    return result
}

// ---------------------------------------------------------------------------
// Java_com_github_ojilon_cooda_nativebridge_NativeBackend_isZipCandidateNative
//   native boolean isZipCandidateNative(String pathOrName, String mimeType)
// ---------------------------------------------------------------------------
@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_isZipCandidateNative :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, path_or_name: android.jstring, mime_type: android.jstring) -> android.jboolean {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    // --- Java String -> Odin string ---------------------------------------
    native_path, path_exc := java.string_to((^java.String)(path_or_name))
    if path_exc != nil {
        java.delete_local(path_exc)
        return android.JNI_FALSE
    }
    native_mime, mime_exc := java.string_to((^java.String)(mime_type))
    if mime_exc != nil {
        java.delete_local(mime_exc)
        return android.JNI_FALSE
    }

    // --- Call Odin core ---------------------------------------------------
    result := cooda_core.is_zip_candidate(native_path, native_mime)

    // Return JNI boolean
    if result {
        return android.JNI_TRUE
    }
    return android.JNI_FALSE
}
