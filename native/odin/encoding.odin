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
import "core:unicode/utf8"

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

// Encodes each UTF-16 code unit as binary digits separated by spaces ("hi" → "1101000 1101001").
// Mirrors TextCodec.binaryEncode(String).
@(private = "file")
write_utf16_unit_binary :: proc(b: ^strings.Builder, unit: u16) {
	// Minimal binary representation without leading zeros, matching
	// Java's Integer.toBinaryString(char) (zero still encodes as "0").
	if unit == 0 {
		strings.write_byte(b, '0')
		return
	}
	started := false
	for bit := 15; bit >= 0; bit -= 1 {
		if ((unit >> uint(bit)) & 1) != 0 {
			started = true
		}
		if started {
			strings.write_byte(b, '1' if ((unit >> uint(bit)) & 1) != 0 else '0')
		}
	}
}

@(private = "file")
write_rune_utf8 :: proc(b: ^strings.Builder, r: rune) {
	buf, size := utf8.encode_rune(r)
	for i in 0..<size {
		strings.write_byte(b, buf[i])
	}
}

// Encodes each UTF-16 code unit as its binary digits separated by spaces
// ("hi" -> "1101000 1101001"). Mirrors TextCodec.binaryEncode(String).
binary_encode :: proc(input: string, allocator := context.allocator) -> string {
	b := strings.builder_make(allocator)
	first := true
	i := 0
	for i < len(input) {
		r, size := utf8.decode_rune_in_string(input[i:])
		if size <= 0 {
			size = 1
		}
		i += size
		if r <= 0xFFFF {
			if !first {
				strings.write_byte(&b, ' ')
			}
			first = false
			write_utf16_unit_binary(&b, u16(r))
		} else {
			// Non-BMP rune -> UTF-16 surrogate pair (two Java chars).
			v := u32(r) - 0x10000
			hi := u16(0xD800 + (v >> 10))
			lo := u16(0xDC00 + (v & 0x3FF))
			if !first {
				strings.write_byte(&b, ' ')
			}
			first = false
			write_utf16_unit_binary(&b, hi)
			strings.write_byte(&b, ' ')
			write_utf16_unit_binary(&b, lo)
		}
	}
	return strings.to_string(b)
}

// Decodes space-separated binary groups (each group is one UTF-16 code unit)
// back into a UTF-8 string. Stops at invalid input.
binary_decode :: proc(input: string, allocator := context.allocator) -> string {
	b := strings.builder_make(allocator)
	pending_hi := -1
	i := 0
	n := len(input)
	for i < n {
		for i < n && (input[i] == ' ' || input[i] == '\t' || input[i] == '\n' || input[i] == '\r') {
			i += 1
		}
		if i >= n {
			break
		}
		if input[i] != '0' && input[i] != '1' {
			break
		}
		acc := 0
		for i < n && (input[i] == '0' || input[i] == '1') {
			acc = (acc << 1) | (1 if input[i] == '1' else 0)
			i += 1
		}
		unit := u16(acc & 0xFFFF)
		if unit >= 0xD800 && unit <= 0xDBFF {
			if pending_hi >= 0 {
				write_rune_utf8(&b, utf8.RUNE_ERROR)
			}
			pending_hi = int(unit)
		} else if unit >= 0xDC00 && unit <= 0xDFFF && pending_hi >= 0 {
			r := rune(0x10000 + ((pending_hi - 0xD800) << 10) + (int(unit) - 0xDC00))
			write_rune_utf8(&b, r)
			pending_hi = -1
		} else {
			if pending_hi >= 0 {
				write_rune_utf8(&b, utf8.RUNE_ERROR)
				pending_hi = -1
			}
			write_rune_utf8(&b, rune(unit))
		}
	}
	if pending_hi >= 0 {
		write_rune_utf8(&b, utf8.RUNE_ERROR)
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
