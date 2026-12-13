// =============================================================================
// native/odin/cooda_core.odin — Pure Odin core logic
//
// Ported from:
//   * common/util/ZipHeuristics.java   (pure string logic)
//   * cpp/modules/zip_heuristics/      (C++23, soon to be removed)
//
// These are side-effect-free functions: string in, bool out.
// No Android types, no JNI, no file I/O.
// =============================================================================

package cooda_core

import "core:strings"

// ---------------------------------------------------------------------------
// ZIP heuristic — pure string logic
// Returns true when the mime type or file name strongly suggests a ZIP archive.
// ---------------------------------------------------------------------------

ZIP_MIME :: "application/zip"

ZIP_EXTENSIONS :: []string{".zip", ".jar", ".apk", ".aab", ".xapk", ".apks"}

is_zip_candidate :: proc(path_or_name: string, mime_type: string) -> bool {
    // MIME first (case-insensitive via equal_fold)
    mime_match := strings.equal_fold(mime_type, ZIP_MIME)
    if mime_match {
        return true
    }
    // Extension heuristic — check full path/name (covers last component)
    if path_or_name == "" {
        return false
    }
    for ext in ZIP_EXTENSIONS {
        if strings.has_suffix(path_or_name, ext) {
            return true
        }
    }
    return false
}

// ---------------------------------------------------------------------------
// Native version string — diagnostic
// ---------------------------------------------------------------------------

native_version :: proc() -> string {
    return "cooda_native/0.3.0+odin"
}

// ---------------------------------------------------------------------------
// Base64 encode — pure encoding (placeholder, delegates to Java for now)
// ---------------------------------------------------------------------------

base64_encode :: proc(input: string) -> string {
    // TODO: implement in pure Odin when needed
    return ""
}

// ---------------------------------------------------------------------------
// Base64 decode — pure decoding (placeholder)
// ---------------------------------------------------------------------------

base64_decode :: proc(input: string) -> string {
    // TODO: implement in pure Odin when needed
    return ""
}
