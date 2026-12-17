// =============================================================================
// native/selfcheck/ — host-side sanity checks for the Odin core
//
// Separate package (not `cooda_core`) so it is never compiled into the Android
// .so. Mirrors the JUnit tests in modules/logic-core so both cores agree:
//
//     odin run native/selfcheck
//
// Exits with a panic on failure (visible in the terminal and non-zero).
// =============================================================================

package selfcheck

import "core:fmt"
import cooda "../odin"

@(private="file")
expect_eq_bool :: proc(name: string, got, want: bool) -> bool {
	if got != want {
		fmt.eprintfln("FAIL %s: got %v, want %v", name, got, want)
		return false
	}
	return true
}

@(private="file")
expect_eq_int :: proc(name: string, got, want: int) -> bool {
	if got != want {
		fmt.eprintfln("FAIL %s: got %d, want %d", name, got, want)
		return false
	}
	return true
}

@(private="file")
expect_eq_str :: proc(name: string, got, want: string) -> bool {
	if got != want {
		fmt.eprintfln("FAIL %s: got %q, want %q", name, got, want)
		return false
	}
	return true
}

// Runs every check; returns the number of failures.
run_self_checks :: proc() -> int {
	failures := 0

	// --- Binary classifier -------------------------------------------------
	classifier := cooda.make_classifier(0.0)
	text := transmute([]byte)string("hello world\nsecond line")
	if !expect_eq_bool("text is not binary", cooda.is_binary(classifier, text, "notes.txt"), false) {
		failures += 1
	}
	png := []byte{0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}
	if !expect_eq_bool("png magic is binary", cooda.is_binary(classifier, png, "image.bin"), true) {
		failures += 1
	}
	if !expect_eq_bool("strict text ext wins", cooda.is_binary(classifier, png[:4], "script.py", true), false) {
		failures += 1
	}
	if !expect_eq_bool("strict binary ext wins", cooda.is_binary(classifier, text, "fake.png", true), true) {
		failures += 1
	}
	if !expect_eq_bool("utf8 sample valid", cooda.is_utf8_sample(transmute([]byte)string("héllo wörld")), true) {
		failures += 1
	}
	if !expect_eq_bool("utf8 sample broken", cooda.is_utf8_sample([]byte{0xC3, 0x28}), false) {
		failures += 1
	}
	if !expect_eq_int("threshold default", cooda.classifier_threshold(classifier), 6) {
		failures += 1
	}
	if !expect_eq_int("threshold 0.5", cooda.classifier_threshold(cooda.make_classifier(0.5)), 3) {
		failures += 1
	}
	if !expect_eq_int("threshold 1.0", cooda.classifier_threshold(cooda.make_classifier(1.0)), 1) {
		failures += 1
	}
	if !expect_eq_str("extension of zip", cooda.extension_of("/a/b/file.zip"), "zip") {
		failures += 1
	}
	if !expect_eq_str("extension of dot dir", cooda.extension_of("dir.with.dot/file"), "") {
		failures += 1
	}

	// --- File names (cooda_core.odin) --------------------------------------
	if !expect_eq_str("name without ext", cooda.get_file_name_without_extension("/tmp/archive.tar.gz"), "archive.tar") {
		failures += 1
	}
	if !expect_eq_str("ext lower path", cooda.get_file_extension("/sdcard.bak/a"), "") {
		failures += 1
	}
	if !expect_eq_bool("is_space blank", cooda.is_space("  \t\n"), true) {
		failures += 1
	}
	if !expect_eq_bool("zip candidate by ext", cooda.is_zip_candidate("app.APK", ""), true) {
		failures += 1
	}
	if !expect_eq_bool("zip candidate by mime", cooda.is_zip_candidate("", "application/zip"), true) {
		failures += 1
	}

	// --- Versioning --------------------------------------------------------
	if !expect_eq_int("version 1.2.3 < 1.10.0", cooda.version_compare("1.2.3", "1.10.0"), -1) {
		failures += 1
	}
	if !expect_eq_int("version alpha < stable", cooda.version_compare("1.0.0-alpha", "1.0.0"), -1) {
		failures += 1
	}
	if !expect_eq_int("version equal", cooda.version_compare("2.0.0-beta1", "2.0.0-BETA2"), 0) {
		failures += 1
	}

	// --- Encoding ----------------------------------------------------------
	encoded := cooda.base64_encode(transmute([]byte)string("hello cooda"), context.temp_allocator)
	if !expect_eq_str("base64 encode", encoded, "aGVsbG8gY29vZGE=") {
		failures += 1
	}
	decoded, decoded_ok := cooda.base64_decode(encoded, context.temp_allocator)
	if !expect_eq_bool("base64 decode ok", decoded_ok, true) {
		failures += 1
	}
	if !expect_eq_str("base64 roundtrip", string(decoded), "hello cooda") {
		failures += 1
	}
	if !expect_eq_str("base64 unpadded decode", string(base64_decode_ok("aGVsbG8", context.temp_allocator)), "hello") {
		failures += 1
	}
	if !expect_eq_str("binary encode", cooda.binary_encode("hi", context.temp_allocator), "1101000 1101001") {
		failures += 1
	}
	if !expect_eq_str("binary decode", cooda.binary_decode("1101000 1101001", context.temp_allocator), "hi") {
		failures += 1
	}

	if failures == 0 {
		fmt.println("cooda_core self-checks passed")
	}
	return failures
}

base64_decode_ok :: proc(input: string, allocator := context.temp_allocator) -> []byte {
	data, _ := cooda.base64_decode(input, allocator)
	return data
}

main :: proc() {
	if run_self_checks() != 0 {
		panic("cooda_core self-checks failed")
	}
}
