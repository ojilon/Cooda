// =============================================================================
// native/odin/logging.odin — native logging to logcat
//
// Native-side logging for Odin code. Java-side logging stays in the pure core
// (modules/logic-core/.../logic/logging → ILog → logcat). Native code logs
// directly through <android/log.h> with the same tag/format conventions:
//
//   [2026-12-16 13:04:21.118] [ERROR/Tag] message (at file.odin:42)
//
// On non-Android targets the calls compile to no-ops except for the optional
// stderr fallback (build with -define:COODA_NATIVE_STDERR=true to enable it
// for host debugging).
// =============================================================================

package cooda_core

import "core:fmt"
import "core:strings"

LogLevel :: enum int {
	VERBOSE = 0,
	DEBUG   = 1,
	INFO    = 2,
	WARN    = 3,
	ERROR   = 4,
}

level_label :: proc(level: LogLevel) -> string {
	switch level {
	case .VERBOSE: return "VERBOSE"
	case .DEBUG:   return "DEBUG"
	case .INFO:    return "INFO"
	case .WARN:    return "WARNING"
	case .ERROR:   return "ERROR"
	}
	return "INFO"
}

// Timestamp formatted as "yyyy-MM-dd HH:mm:ss.SSS" in UTC, matching
// Constants.DEBUG_LOGS_DATE_FORMAT. `buf` must be at least 24 bytes.
format_timestamp :: proc(buf: []byte, unix_nanos: i64) -> string {
	secs := unix_nanos / 1_000_000_000
	millis := (unix_nanos % 1_000_000_000) / 1_000_000
	// Time -> UTC DateTime via core:time (see time_bridge.odin).
	t := time_from_unix(secs, 0)
	date_time, ok := time_to_datetime_utc(t)
	if !ok {
		return "1970-01-01 00:00:00.000"
	}
	return fmt.bprintf(buf, "%04d-%02d-%02d %02d:%02d:%02d.%03d",
		date_time.year, int(date_time.month), int(date_time.day),
		int(date_time.hour), int(date_time.minute), int(date_time.second), int(millis))
}

// Formats one log line without the trailing newline:
//   [ts] [LEVEL/Tag] message (at file:line)
format_line :: proc(b: ^strings.Builder, level: LogLevel, tag, message: string,
	location := #caller_location) {
	ts_buf: [32]byte
	ts := format_timestamp(ts_buf[:], now_unix_nanos())
	strings.write_byte(b, '[')
	strings.write_string(b, ts)
	strings.write_string(b, "] [")
	strings.write_string(b, level_label(level))
	strings.write_byte(b, '/')
	strings.write_string(b, tag)
	strings.write_string(b, "] ")
	strings.write_string(b, message)
	if location.file_path != "" {
		file := location.file_path
		// keep only the base name
		for i := len(file) - 1; i >= 0; i -= 1 {
			if file[i] == '/' || file[i] == '\\' {
				file = file[i+1:]
				break
			}
		}
		strings.write_string(b, " (at ")
		strings.write_string(b, file)
		strings.write_byte(b, ':')
		strings.write_int(b, int(location.line))
		strings.write_byte(b, ')')
	}
}

@(private = "file")
COODA_NATIVE_STDERR :: #config(COODA_NATIVE_STDERR, false)

// Writes a preformatted line to logcat on Android, or stderr when the
// COODA_NATIVE_STDERR define is set on a host build.
_raw_log :: proc(level: LogLevel, tag: string, text: string) {
	when ODIN_OS == .Linux && ODIN_PLATFORM_SUBTARGET == .Android {
		android_log_write(level, tag, text)
	} else when COODA_NATIVE_STDERR {
		fmt.eprintfln("[%s/%s] %s", level_label(level), tag, text)
	} else {
		_ = level
		_ = tag
		_ = text
	}
}

log_native :: proc(level: LogLevel, tag, message: string, location := #caller_location) {
	b := strings.builder_make(context.temp_allocator)
	format_line(&b, level, tag, message, location)
	_raw_log(level, tag, strings.to_string(b))
}

vlog :: proc(tag, message: string, loc := #caller_location) { log_native(.VERBOSE, tag, message, loc) }
dlog :: proc(tag, message: string, loc := #caller_location) { log_native(.DEBUG,   tag, message, loc) }
ilog :: proc(tag, message: string, loc := #caller_location) { log_native(.INFO,    tag, message, loc) }
wlog :: proc(tag, message: string, loc := #caller_location) { log_native(.WARN,    tag, message, loc) }
elog :: proc(tag, message: string, loc := #caller_location) { log_native(.ERROR,   tag, message, loc) }
