// =============================================================================
// native/odin/cooda_core.odin — Pure Odin core
//
// Pure, side-effect-free logic that mirrors :modules:logic-core (Java) so the
// native backend and the JVM can answer the same questions. Everything here is
// allocator-free (inputs borrowed, results slice into the input) unless noted.
//
// Modules:
//   - cooda_core.odin    ZIP detection, file names, whitespace  (existing)
//   - tables.odin        generated magic/extension tables
//   - classifier.odin    binary-vs-text classification (mirrors BinaryClassifier)
//   - encoding.odin      base64 / hex / url helpers (mirrors TextCodec)
//   - versioning.odin    semantic version ordering (mirrors VersionOrder)
//   - logging.odin       log-line formatting (mirrors LogFormatter)
// =============================================================================

package cooda_core

import "core:strings"

ZIP_MIME :: "application/zip"
ZIP_EXTENSIONS :: []string{".zip", ".jar", ".apk", ".aab", ".xapk", ".apks"}

is_zip_candidate :: proc(path_or_name: string, mime_type: string) -> bool {
    if strings.equal_fold(mime_type, ZIP_MIME) {
        return true
    }
    if len(path_or_name) == 0 {
        return false
    }
    for ext in ZIP_EXTENSIONS {
        if has_suffix_fold(path_or_name, ext) {
            return true
        }
    }
    return false
}

get_file_extension :: proc(path: string) -> string {
    if len(path) == 0 {
        return ""
    }
    last_dot := strings.last_index_byte(path, '.')
    last_sep := strings.last_index_byte(path, '/')
    back_sep := strings.last_index_byte(path, '\\')
    if back_sep > last_sep {
        last_sep = back_sep
    }
    if last_dot == -1 || last_sep >= last_dot {
        return ""
    }
    return path[last_dot+1:len(path)]
}

get_file_name_without_extension :: proc(path: string) -> string {
    if len(path) == 0 {
        return ""
    }
    last_dot := strings.last_index_byte(path, '.')
    last_sep := strings.last_index_byte(path, '/')
    back_sep := strings.last_index_byte(path, '\\')
    if back_sep > last_sep {
        last_sep = back_sep
    }
    if last_dot == -1 || last_sep >= last_dot {
        if last_sep == -1 {
            return path
        }
        return path[last_sep+1:len(path)]
    }
    if last_sep == -1 {
        return path[0:last_dot]
    }
    return path[last_sep+1:last_dot]
}

is_space :: proc(s: string) -> bool {
    if len(s) == 0 {
        return true
    }
    for i in 0..<len(s) {
        c := s[i]
        if c > 32 {
            return false
        }
    }
    return true
}

archive_get_type :: proc() -> string {
    return "Compressed::ZIPArchive"
}

native_version :: proc() -> string {
    return "cooda_native/0.3.0+odin"
}
