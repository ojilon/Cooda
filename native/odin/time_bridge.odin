// =============================================================================
// native/odin/time_bridge.odin — core:time helpers (UTC datetime)
//
// Thin, allocation-free wrappers so logging.odin can format timestamps
// without importing the whole core:time API surface.
// =============================================================================

package cooda_core

import t "core:time"
import dt "core:time/datetime"

// Time from unix seconds/nanos. Returns the zero Time when out of range.
time_from_unix :: proc(secs: i64, nanos: i64 = 0) -> t.Time {
	return t.unix(secs, nanos)
}

// Unix nanoseconds since the epoch (wall clock).
now_unix_nanos :: proc() -> i64 {
	return t.time_to_unix_nano(t.now())
}

// Converts a Time to a UTC DateTime. `ok` is false when the Time is outside
// the representable range (or Time is zero).
time_to_datetime_utc :: proc(time: t.Time) -> (result: dt.DateTime, ok: bool) {
	d, valid := t.time_to_datetime(time)
	return d, valid
}
