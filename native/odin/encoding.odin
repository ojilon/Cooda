// =============================================================================
// native/odin/encoding.odin — text encoding helpers
//
// Mirrors the hot paths of modules/logic-core/.../logic/text/TextCodec.java:
//   - base64 encode/decode (via core:encoding/base64)
//   - binary (0/1) encode/decode
//   - hex encode/decode (small helper, used by logging/tests)
// Note: URL encoding on Android still goes through java.net.URLEncoder
// (charset-aware); not duplicated here to avoid subtle %-escaping drift.
// =============================================================================

package cooda_core

import "core:encoding/base64"
import "core:strings"
import "core:mem"

// Base64 decodes into a newly allocated byte slice.
// Tolerates missing trailing padding and surrounding whitespace (like
// TextCodec.base64Decode). Caller owns the result (free with the allocator).
base64_decode :: proc(input: string, allocator := context.allocator) -> ([]byte, bool) {
	trimmed := strings.trim_space(input)
	if len(trimmed) == 0 {
		return nil, true
	}
	padded := pad_base64(trimmed, context.temp_allocator)
	data, err := base64.decode(padded, allocator = allocator)
	if err != nil {
		return nil, false
	}
	return data, true
}

// Adds '=' padding when the length is not a multiple of 4.
pad_base64 :: proc(s: string, allocator := context.temp_allocator) -> string {
	rem := len(s) % 4
	if rem == 0 {
		return s
	}
	b := strings.builder_make(allocator)
	strings.write_string(&b, s)
	for rem < 4 {
		strings.write_byte(&b, '=')
		rem += 1
	}
	return strings.to_string(b)
}

// Base64 encodes to a padded, non-wrapped string (TextCodec.base64Encode2String).
base64_encode :: proc(data: []byte, allocator := context.allocator) -> string {
	if len(data) == 0 {
		return ""
	}
	encoded, err := base64.encode(data, allocator = allocator)
	if err != nil {
		return ""
	}
	return encoded
}

// Encodes each byte as 8 binary digits separated by spaces ("hi" → "1101000 1101001").
// Mirrors TextCodec.binaryEncode(String).
binary_encode :: proc(input: string, allocator := context.allocator) -> string {
	b := strings.builder_make(allocator)
	for i in 0..<len(input) {
		if i > 0 {
			strings.write_byte(&b, ' ')
		}
		v := input[i]
		for bit := 7; bit >= 0; bit -= 1 {
			if (v & (1 << uint(bit))) != 0 {
				strings.write_byte(&b, '1')
			} else {
				strings.write_byte(&b, '0')
			}
		}
	}
	return strings.to_string(b)
}

// Decodes space-separated 8-bit groups back into bytes.
// Stops at invalid input and returns what was decoded so far.
binary_decode :: proc(input: string, allocator := context.allocator) -> string {
	b := strings.builder_make(allocator)
	acc := 0
	bits := 0
	for i in 0..<len(input) {
		c := input[i]
		if c == ' ' || c == '\t' || c == '\n' || c == '\r' {
			continue
		}
		if c != '0' && c != '1' {
			break
		}
		acc = (acc << 1) | (1 if c == '1' else 0)
		bits += 1
		if bits == 8 {
			strings.write_byte(&b, byte(acc))
			acc = 0
			bits = 0
		}
	}
	return strings.to_string(b)
}

// Lower-case hex encoding of arbitrary bytes.
hex_encode :: proc(data: []byte, allocator := context.allocator) -> string {
	HEX := [16]byte{'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'}
	b := strings.builder_make(allocator)
	for v in data {
		strings.write_byte(&b, HEX[v >> 4])
		strings.write_byte(&b, HEX[v & 0x0F])
	}
	return strings.to_string(b)
}
