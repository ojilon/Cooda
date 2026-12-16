// =============================================================================
// native/odin/versioning.odin — semantic version ordering
//
// Mirrors modules/logic-core/.../logic/versioning/VersionOrder.java:
//   - normalise: trim, lower-case, spaces become '-'
//   - split "core-label" on the first '-'
//   - compare dot-separated numeric core parts (missing/non-numeric = 0)
//   - labels compare by stage priority: alpha < beta < rc < pr < stable
// =============================================================================

package cooda_core

import "core:strings"

ReleaseStage :: enum int {
	ALPHA             = 1,
	BETA              = 2,
	RELEASE_CANDIDATE = 3,
	PRE_RELEASE       = 4,
	STABLE            = 5,
}

stage_priority :: proc(stage: ReleaseStage) -> int {
	return int(stage)
}

// Lookup by version label prefix (e.g. "beta2" → BETA); empty/unknown → STABLE.
stage_from_label :: proc(label: string) -> ReleaseStage {
	if len(label) == 0 {
		return .STABLE
	}
	if has_prefix_fold(label, "alpha") {
		return .ALPHA
	}
	if has_prefix_fold(label, "beta") {
		return .BETA
	}
	if has_prefix_fold(label, "rc") {
		return .RELEASE_CANDIDATE
	}
	if has_prefix_fold(label, "pr") {
		return .PRE_RELEASE
	}
	if has_prefix_fold(label, "stable") {
		return .STABLE
	}
	return .STABLE
}

has_prefix_fold :: proc(s, prefix: string) -> bool {
	if len(prefix) > len(s) {
		return false
	}
	return extension_equals(s[:len(prefix)], prefix)
}

// Dot-separated numeric core compare. Non-numeric parts count as 0.
compare_core :: proc(a, b: string) -> int {
	ai := 0
	bi := 0
	for {
		a_end := ai
		for a_end < len(a) && a[a_end] != '.' {
			a_end += 1
		}
		b_end := bi
		for b_end < len(b) && b[b_end] != '.' {
			b_end += 1
		}
		x := parse_int_or_zero(a[ai:a_end])
		y := parse_int_or_zero(b[bi:b_end])
		if x != y {
			return -1 if x < y else 1
		}
		done_a := a_end >= len(a)
		done_b := b_end >= len(b)
		if done_a && done_b {
			break
		}
		ai = a_end if done_a else a_end + 1
		bi = b_end if done_b else b_end + 1
	}
	return 0
}

parse_int_or_zero :: proc(s: string) -> int {
	if len(s) == 0 {
		return 0
	}
	value := 0
	for i in 0..<len(s) {
		c := s[i]
		if c < '0' || c > '9' {
			return 0
		}
		value = value*10 + int(c - '0')
	}
	return value
}

index_dash :: proc(s: string) -> int {
	for i in 0..<len(s) {
		if s[i] == '-' {
			return i
		}
	}
	return -1
}

// trim → lower-case → spaces become '-'. Result is allocated with `allocator`.
normalize_version :: proc(v: string, allocator := context.allocator) -> string {
	trimmed := trim_spaces(v)
	if len(trimmed) == 0 {
		return ""
	}
	b := strings.builder_make(allocator)
	for i in 0..<len(trimmed) {
		c := trimmed[i]
		if c == ' ' {
			strings.write_byte(&b, '-')
		} else {
			strings.write_byte(&b, lower_ascii(c))
		}
	}
	return strings.to_string(b)
}

trim_spaces :: proc(s: string) -> string {
	start := 0
	end := len(s)
	for start < end && is_ascii_space(s[start]) {
		start += 1
	}
	for end > start && is_ascii_space(s[end-1]) {
		end -= 1
	}
	return s[start:end]
}

is_ascii_space :: proc(c: byte) -> bool {
	return c == ' ' || c == '\t' || c == '\n' || c == '\r'
}

// Compares two version strings. Returns <0, 0 or >0 like a Comparator.
// Allocates the normalized strings in `allocator` (default: temp allocator).
version_compare :: proc(v1, v2: string, allocator := context.temp_allocator) -> int {
	a := normalize_version(v1, allocator)
	b := normalize_version(v2, allocator)

	a_dash := index_dash(a)
	b_dash := index_dash(b)

	a_core := a[:a_dash] if a_dash >= 0 else a
	b_core := b[:b_dash] if b_dash >= 0 else b

	core := compare_core(a_core, b_core)
	if core != 0 {
		return core
	}
	a_label := a[a_dash+1:] if a_dash >= 0 else ""
	b_label := b[b_dash+1:] if b_dash >= 0 else ""
	p1 := stage_priority(stage_from_label(a_label))
	p2 := stage_priority(stage_from_label(b_label))
	if p1 == p2 {
		return 0
	}
	return -1 if p1 < p2 else 1
}
