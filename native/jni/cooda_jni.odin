// =============================================================================
// native/jni/cooda_jni.odin — Odin JNI routes to cooda_core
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

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeVersion :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    result, exc := java.string_from(cooda_core.native_version())
    if exc != nil {
        java.delete_local(exc)
        empty, _ := java.string_from("")
        return empty
    }
    return result
}

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_isZipCandidateNative :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, path_or_name: android.jstring, mime_type: android.jstring) -> android.jboolean {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_path, conv_exc := java.string_to((^java.String)(path_or_name))
    if conv_exc != nil {
        java.delete_local(conv_exc)
        return android.JNI_FALSE
    }
    native_mime, mime_exc := java.string_to((^java.String)(mime_type))
    if mime_exc != nil {
        java.delete_local(mime_exc)
        return android.JNI_FALSE
    }

    if cooda_core.is_zip_candidate(native_path, native_mime) {
        return android.JNI_TRUE
    }
    return android.JNI_FALSE
}

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeGetFileExtension :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, path: android.jstring) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_path, conv_exc := java.string_to((^java.String)(path))
    if conv_exc != nil {
        java.delete_local(conv_exc)
        empty, _ := java.string_from("")
        return empty
    }

    result, exc := java.string_from(cooda_core.get_file_extension(native_path))
    if exc != nil {
        java.delete_local(exc)
        empty, _ := java.string_from("")
        return empty
    }
    return result
}

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeGetFileNameWithoutExtension :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, path: android.jstring) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_path, conv_exc := java.string_to((^java.String)(path))
    if conv_exc != nil {
        java.delete_local(conv_exc)
        empty, _ := java.string_from("")
        return empty
    }

    result, exc := java.string_from(cooda_core.get_file_name_without_extension(native_path))
    if exc != nil {
        java.delete_local(exc)
        empty, _ := java.string_from("")
        return empty
    }
    return result
}

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeIsSpace :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject, s: android.jstring) -> android.jboolean {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    native_s, conv_exc := java.string_to((^java.String)(s))
    if conv_exc != nil {
        java.delete_local(conv_exc)
        return android.JNI_TRUE
    }

    if cooda_core.is_space(native_s) {
        return android.JNI_TRUE
    }
    return android.JNI_FALSE
}

@(export)
Java_com_github_ojilon_cooda_nativebridge_NativeBackend_nativeArchiveGetType :: proc "c" (env: ^android.JNIEnv, clazz: android.jobject) -> android.jstring {
    context = runtime.default_context()
    defer free_all(context.temp_allocator)

    result, exc := java.string_from(cooda_core.archive_get_type())
    if exc != nil {
        java.delete_local(exc)
        empty, _ := java.string_from("")
        return empty
    }
    return result
}
