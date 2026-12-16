// =============================================================================
// native/jni/cooda_jni.odin — Odin JNI routes to cooda_core
//
// Exported symbols follow the JNI naming convention
//   Java_<package>_<class>_<method>
// and match the native declarations in
//   native/bridge/.../NativeBackend.java
//
// Keep the surface small: primitives, short strings, and bounded byte samples.
// =============================================================================

package cooda_jni

import "base:runtime"
import android "core:sys/android"
import java "vendor:android/java"

import cooda_core "../odin"

@(export)
JNI_OnLoad :: proc "c" (vm: ^android.JavaVM, reserved: rawptr) -> android.jint {
    context = runtime.default_context()
    android.jni_set_vm(vm)
    return android.JNI_VERSION_1_6
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

@(private)
str_from :: proc(text: string) -> android.jstring {
    result, exc := java.string_from(text)
    if exc != nil {
        java.delete_local(exc)
        empty, _ := java.string_from("")
        return cast(android.jstring)empty
    }
    return cast(android.jstring)result
}

@(private)
str_to :: proc(s: android.jstring) -> (text: string, ok: bool) {
    converted, exc := java.string_to((^java.String)(s))
    if exc != nil {
        java.delete_local(exc)
        return "", false
    }
    return converted, true
}

// ---------------------------------------------------------------------------
// Diagnostics
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeVersion :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)
    return str_from(cooda_core.native_version())
}

// ---------------------------------------------------------------------------
// Archive / ZIP heuristics
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_isZipCandidateNative :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, path_or_name: android.jstring, mime_type: android.jstring) -> android.jboolean {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_path, path_ok := str_to(path_or_name)
    if !path_ok {
        return android.JNI_FALSE
    }
    native_mime, mime_ok := str_to(mime_type)
    if !mime_ok {
        return android.JNI_FALSE
    }

    if cooda_core.is_zip_candidate(native_path, native_mime) {
        return android.JNI_TRUE
    }
    return android.JNI_FALSE
}

// ---------------------------------------------------------------------------
// File names
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeGetFileExtension :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, path: android.jstring) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_path, ok := str_to(path)
    if !ok {
        return str_from("")
    }
    return str_from(cooda_core.get_file_extension(native_path))
}

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeGetFileNameWithoutExtension :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, path: android.jstring) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_path, ok := str_to(path)
    if !ok {
        return str_from("")
    }
    return str_from(cooda_core.get_file_name_without_extension(native_path))
}

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeIsSpace :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, s: android.jstring) -> android.jboolean {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_s, ok := str_to(s)
    if !ok {
        return android.JNI_TRUE
    }
    if cooda_core.is_space(native_s) {
        return android.JNI_TRUE
    }
    return android.JNI_FALSE
}

// ---------------------------------------------------------------------------
// Archive type
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeArchiveGetType :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)
    return str_from(cooda_core.archive_get_type())
}

// ---------------------------------------------------------------------------
// Binary classification (mirrors BinaryClassifier.isBinary)
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeIsBinary :: proc "c" (
    env: ^android.JNIEnv,
    clazz: android.jobject,
    sample: android.jbyteArray,
    bytes_read: android.jint,
    file_name: android.jstring,
    strict_policy: android.jboolean,
) -> android.jboolean {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    if sample == nil || bytes_read <= 0 {
        // Empty file: treated as text, like BinaryClassifier.
        return android.JNI_FALSE
    }

    array_len := java.array_length(cast(^java.Object)sample)
    actual_bytes := bytes_read
    if actual_bytes > array_len {
        actual_bytes = array_len
    }
    if actual_bytes <= 0 {
        return android.JNI_FALSE
    }

    name, name_ok := str_to(file_name)
    if !name_ok {
        name = ""
    }

    // Copy the bounded sample into Odin memory (single JNI region copy).
    buffer := make([]byte, actual_bytes, context.temp_allocator)
    exc := java.array_get_region(cast(^java.ByteArray)sample, 0, buffer)
    if exc != nil {
        java.delete_local(exc)
        return android.JNI_FALSE
    }

    classifier := cooda_core.make_classifier(0.0)
    binary := cooda_core.is_binary(classifier, buffer, name, strict_policy != 0)
    if binary {
        return android.JNI_TRUE
    }
    return android.JNI_FALSE
}

// ---------------------------------------------------------------------------
// Version ordering (mirrors VersionOrder)
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeVersionCompare :: proc "c" (
    env: ^android.JNIEnv,
    clazz: android.jobject,
    v1: android.jstring,
    v2: android.jstring,
) -> android.jint {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    a, a_ok := str_to(v1)
    b, b_ok := str_to(v2)
    if !a_ok || !b_ok {
        return 0
    }
    result := cooda_core.version_compare(a, b)
    if result < 0 {
        return -1
    }
    if result > 0 {
        return 1
    }
    return 0
}

// ---------------------------------------------------------------------------
// Base64 encoding (mirrors TextCodec.base64Encode2String)
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeBase64Encode :: proc "c" (
    env: ^android.JNIEnv,
    clazz: android.jobject,
    data: android.jbyteArray,
) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    if data == nil {
        return str_from("")
    }
    length := java.array_length(cast(^java.Object)data)
    if length <= 0 {
        return str_from("")
    }

    buffer := make([]byte, length, context.temp_allocator)
    exc := java.array_get_region(cast(^java.ByteArray)data, 0, buffer)
    if exc != nil {
        java.delete_local(exc)
        return str_from("")
    }

    encoded := cooda_core.base64_encode(buffer, context.temp_allocator)
    return str_from(encoded)
}

// ---------------------------------------------------------------------------
// Base64 decoding
// ---------------------------------------------------------------------------

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeBase64Decode :: proc "c" (
    env: ^android.JNIEnv,
    clazz: android.jobject,
    text: android.jstring,
) -> android.jbyteArray {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    input, ok := str_to(text)
    if !ok {
        return nil
    }
    decoded, valid := cooda_core.base64_decode(input, context.temp_allocator)
    if !valid {
        return nil
    }
    out, exc := java.array_new(java.ByteArray, i32(len(decoded)))
    if exc != nil || out == nil {
        if exc != nil {
            java.delete_local(exc)
        }
        return nil
    }
    if len(decoded) > 0 {
        set_exc := java.array_set_region(out, 0, decoded)
        if set_exc != nil {
            java.delete_local(set_exc)
            return nil
        }
    }
    return cast(android.jbyteArray)out
}
