// =============================================================================
// native/odin/classifier.odin — binary/text classifier
//
// Mirrors modules/logic-core/.../logic/binary/BinaryClassifier.java:
//   magic number +6, entropy +4 (scaled by sample/256), binary content +2,
//   binary extension +1; threshold = max(1, round(6 * (1 - aggressiveness))).
//
// Unlike the Java version, no allocation is needed: callers borrow the sample
// and the file name. Use `free_all(context.temp_allocator)` only if a helper
// returns an allocated string (none of the classifiers do).
// =============================================================================

package cooda_core

import "core:strings"
import "core:math"

DEFAULT_SAMPLE_SIZE :: 4096
ENTROPY_THRESHOLD   :: 6.5

MAGIC_NUMBER_WEIGHT  :: 6
ENTROPY_WEIGHT       :: 4
BINARY_CONTENT_WEIGHT :: 2
FILE_EXTENSION_WEIGHT :: 1
WEIGHT_THRESHOLD     :: 6

Classifier :: struct {
	aggressiveness: f64,
}

make_classifier :: proc(aggressiveness: f64 = 0.0) -> Classifier {
	agg := clamp(aggressiveness, 0.0, 1.0)
	return Classifier{aggressiveness = agg}
}

// max(1, round(6 * (1 - aggressiveness)))
classifier_threshold :: proc(c: Classifier) -> int {
	raw := WEIGHT_THRESHOLD * (1.0 - c.aggressiveness)
	adjusted := int(math.round(raw))
	if adjusted < 1 {
		return 1
	}
	return adjusted
}

// Case-insensitive lower-case extension without the dot, or "".
// A slice of the input: no allocation.
extension_of :: proc(name: string) -> string {
	if len(name) == 0 {
		return ""
	}
	last_dot := strings.last_index_byte(name, '.')
	last_slash := strings.last_index_byte(name, '/')
	last_back := strings.last_index_byte(name, '\\')
	last_sep := last_slash if last_slash > last_back else last_back
	if last_dot == -1 || last_sep >= last_dot {
		return ""
	}
	return name[last_dot+1:]
}

// ASCII-only lower-casing into a scratch buffer, or use extension_equals_ignore_case.
extension_equals :: proc(a, b: string) -> bool {
	if len(a) != len(b) {
		return false
	}
	for i in 0..<len(a) {
		if lower_ascii(a[i]) != lower_ascii(b[i]) {
			return false
		}
	}
	return true
}

lower_ascii :: proc(c: byte) -> byte {
	if c >= 'A' && c <= 'Z' {
		return c + 32
	}
	return c
}

table_contains_fold :: proc(table: []string, value: string) -> bool {
	if len(value) == 0 {
		return false
	}
	for entry in table {
		if extension_equals(entry, value) {
			return true
		}
	}
	return false
}

// Lower-case byte substring search without allocation (for `.tar.gz`-style entries).
contains_fold :: proc(haystack, needle: string) -> bool {
	if len(needle) == 0 {
		return true
	}
	if len(needle) > len(haystack) {
		return false
	}
	for i in 0..=len(haystack)-len(needle) {
		ok := true
		for j in 0..<len(needle) {
			if lower_ascii(haystack[i+j]) != lower_ascii(needle[j]) {
				ok = false
				break
			}
		}
		if ok {
			return true
		}
	}
	return false
}

// Case-insensitive suffix check (mirrors strings.has_suffix on folded input).
has_suffix_fold :: proc(s, suffix: string) -> bool {
	if len(suffix) > len(s) {
		return false
	}
	offset := len(s) - len(suffix)
	return contains_fold(s[offset:], suffix)
}

// Parses one hex string ("50 4B 03 04") into bytes.
// Returns the number of bytes written; out must be large enough (max 64).
hex_to_bytes :: proc(hex_string: string, out: []byte) -> int {
	count := 0
	i := 0
	for i < len(hex_string) && count < len(out) {
		// skip spaces
		for i < len(hex_string) && (hex_string[i] == ' ' || hex_string[i] == '\t') {
			i += 1
		}
		if i + 1 >= len(hex_string) {
			break
		}
		hi := hex_digit(hex_string[i])
		lo := hex_digit(hex_string[i+1])
		if hi < 0 || lo < 0 {
			break
		}
		out[count] = byte(hi*16 + lo)
		count += 1
		i += 2
		for i < len(hex_string) && hex_string[i] != ' ' && hex_string[i] != '\t' {
			i += 1
		}
	}
	return count
}

hex_digit :: proc(c: byte) -> int {
	if c >= '0' && c <= '9' {
		return int(c - '0')
	}
	if c >= 'a' && c <= 'f' {
		return int(c - 'a') + 10
	}
	if c >= 'A' && c <= 'F' {
		return int(c - 'A') + 10
	}
	return -1
}

has_magic_number :: proc(sample: []byte) -> bool {
	for entry in MAGIC_HEX {
		magic: [64]byte
		n := hex_to_bytes(entry, magic[:])
		if n == 0 || len(sample) < n {
			continue
		}
		match := true
		for i in 0..<n {
			if sample[i] != magic[i] {
				match = false
				break
			}
		}
		if match {
			return true
		}
	}
	return false
}

has_high_entropy :: proc(sample: []byte) -> bool {
	n := len(sample)
	if n > DEFAULT_SAMPLE_SIZE {
		n = DEFAULT_SAMPLE_SIZE
	}
	if n == 0 {
		return false
	}
	frequency: [256]int
	for i in 0..<n {
		frequency[sample[i]] += 1
	}
	entropy := 0.0
	for freq in frequency {
		if freq > 0 {
			p := f64(freq) / f64(n)
			entropy -= p * math.log2(p)
		}
	}
	return entropy >= ENTROPY_THRESHOLD
}

// Mirrors containsBinaryContent(): NUL → binary; allowed whitespace/control
// bytes skipped; printable ASCII skipped; high bytes allowed when the sample
// is valid UTF-8; anything else non-printable is binary.
contains_binary_content :: proc(sample: []byte) -> bool {
	utf8_ok := -1 // lazy: -1 unknown, 0 false, 1 true
	for i in 0..<len(sample) {
		b := sample[i]
		if b == 0x00 {
			return true
		}
		if b == 0x09 || b == 0x08 || b == 0x0A || b == 0x0D || b == 0x0E {
			continue
		}
		if b >= 0x20 && b <= 0x7E {
			continue
		}
		if b >= 0x80 {
			if utf8_ok == -1 {
				utf8_ok = 1 if is_utf8_sample(sample) else 0
			}
			if utf8_ok == 1 {
				continue
			}
			return true
		}
		if b == 0x7F {
			return true
		}
		if b >= 0x01 && b <= 0x1F {
			return true
		}
	}
	return false
}

// Mirrors BinaryClassifier.isUtf8Sample(): loose UTF-8 validity check.
is_utf8_sample :: proc(sample: []byte) -> bool {
	i := 0
	limit := len(sample)
	for i < limit {
		b := sample[i]
		if b < 0x80 {
			i += 1
			continue
		}
		continuation := 0
		if (b & 0xE0) == 0xC0 {
			if b < 0xC2 {
				return false
			}
			continuation = 1
		} else if (b & 0xF0) == 0xE0 {
			continuation = 2
		} else if (b & 0xF8) == 0xF0 {
			if b > 0xF4 {
				return false
			}
			continuation = 3
		} else {
			return false
		}
		if i + continuation >= limit {
			return true
		}
		for k in 1..=continuation {
			if (sample[i+k] & 0xC0) != 0x80 {
				return false
			}
		}
		i += continuation + 1
	}
	return true
}

// Main entry point. `name` is used for the extension heuristics.
// Mirrors BinaryClassifier.isBinary(sample, bytesRead, fileName, strictPolicy).
is_binary :: proc(c: Classifier, sample: []byte, name: string, strict_policy: bool = false) -> bool {
	ext := extension_of(name)
	if strict_policy {
		if table_contains_fold(BINARY_EXTENSIONS, ext) {
			return true
		}
		if table_contains_fold(TEXT_EXTENSIONS, ext) {
			return false
		}
	}
	if len(sample) == 0 {
		return false
	}

	score := 0
	if has_magic_number(sample) {
		score += MAGIC_NUMBER_WEIGHT
	}
	if has_high_entropy(sample) {
		weight_factor := f64(len(sample)) / 256.0
		if weight_factor > 1.0 {
			weight_factor = 1.0
		}
		score += int(f64(ENTROPY_WEIGHT) * weight_factor)
	}
	if contains_binary_content(sample) {
		score += BINARY_CONTENT_WEIGHT
	}
	if table_contains_fold(BINARY_EXTENSIONS, ext) {
		score += FILE_EXTENSION_WEIGHT
	}
	return score >= classifier_threshold(c)
}
