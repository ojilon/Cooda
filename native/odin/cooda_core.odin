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
import "core:fmt"

// ---------------------------------------------------------------------------
// ZIP heuristic — pure string logic
// Returns true when the mime type or file name strongly suggests a ZIP archive.
// ---------------------------------------------------------------------------

ZIP_MIME :: "application/zip"

ZIP_EXTENSIONS :: [6]string {
    ".zip", ".jar", ".apk", ".aab", ".xapk", ".apks",
}

is_zip_candidate :: proc(path_or_name: string, mime_type: string) -> bool {
    // MIME first
    if mime_type != "" and strings.equal_ci(mime_type, ZIP_MIME) {
        return true
    }
    // Extension heuristic
    if path_or_name == "" {
        return false
    }

    // Take only the final component (works for both / and \ separators)
    slash := strings.last_any(path_or_name, "/\\")
    name := path_or_name
    if slash >= 0 {
        name = path_or_name[slash+1..]
    }
    name = strings.to_lower(name)

    for ext in ZIP_EXTENSIONS {
        if strings.has_suffix(name, ext) {
            return true
        }
    }
    return false
}

// ---------------------------------------------------------------------------
// Native version string — diagnostic
// ---------------------------------------------------------------------------

native_version :: proc() -> cstring {
    return "cooda_native/0.3.0+odin"
}

// ---------------------------------------------------------------------------
// Base64 encode — pure encoding (placeholder, delegates to Java for now)
// ---------------------------------------------------------------------------

base64_encode :: proc(input: []u8) -> cstring {
    // TODO: implement in pure Odin when needed
    return ""
}

// ---------------------------------------------------------------------------
// Base64 decode — pure decoding (placeholder)
// ---------------------------------------------------------------------------

base64_decode :: proc(input: string) -> []u8 {
    // TODO: implement in pure Odin when needed
    return []
}
