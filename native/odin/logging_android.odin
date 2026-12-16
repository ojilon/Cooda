// =============================================================================
// native/odin/logging_android.odin — logcat backend for logging.odin
//
// Only compiled for Android targets (core:sys/android requires it).
// =============================================================================

#+build linux:android

package cooda_core

import android "core:sys/android"

android_log_write :: proc(level: LogLevel, tag: string, text: string) {
	prio: android.android_LogPriority
	switch level {
	case .VERBOSE: prio = .VERBOSE
	case .DEBUG:   prio = .DEBUG
	case .INFO:    prio = .INFO
	case .WARN:    prio = .WARN
	case .ERROR:   prio = .ERROR
	}
	// __android_log_write copies both strings immediately; no need to keep
	// them alive past the call. cstring() works because Odin strings are
	// not guaranteed NUL-terminated, so back them with temp buffers.
	tag_buf := make([]byte, len(tag) + 1, context.temp_allocator)
	copy(tag_buf, tag)
	text_buf := make([]byte, len(text) + 1, context.temp_allocator)
	copy(text_buf, text)
	android.__android_log_write(prio, cstring(raw_data(tag_buf)), cstring(raw_data(text_buf)))
}
