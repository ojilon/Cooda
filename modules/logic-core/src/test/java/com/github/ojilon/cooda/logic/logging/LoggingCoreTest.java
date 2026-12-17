package com.github.ojilon.cooda.logic.logging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class LoggingCoreTest {

    @Test
    public void releaseGateKeepsErrorsOnly() {
        LogGate release = LogGate.release();
        assertFalse(release.allows(LogEntry.Level.DEBUG));
        assertFalse(release.allows(LogEntry.Level.INFO));
        assertTrue(release.allows(LogEntry.Level.WARN));
        assertTrue(release.allows(LogEntry.Level.ERROR));
        assertTrue(LogGate.debug().allows(LogEntry.Level.VERBOSE));
    }

    @Test
    public void errorCarriesOriginAndStackTrace() {
        List<LogEntry> seen = new ArrayList<>();
        CoodaLog log = CoodaLog.release();
        log.addSink(seen::add);
        IllegalArgumentException boom = new IllegalArgumentException("bad value");
        log.error("TestTag", "failed to do thing", boom);

        assertEquals(1, seen.size());
        LogEntry entry = seen.get(0);
        assertEquals(LogEntry.Level.ERROR, entry.level());
        assertEquals("TestTag", entry.tag());
        assertTrue(entry.trace().contains("IllegalArgumentException: bad value"));
        assertTrue(entry.trace().contains("LoggingCoreTest"));
        assertTrue(entry.origin().contains("LoggingCoreTest"));
    }

    @Test
    public void debugSilencedInRelease() {
        List<LogEntry> seen = new ArrayList<>();
        CoodaLog log = CoodaLog.release();
        log.addSink(seen::add);
        log.debug("T", "hidden");
        assertTrue(seen.isEmpty());
        log.setDebugMode(true);
        log.debug("T", "visible");
        assertEquals(1, seen.size());
    }

    @Test
    public void formatterAddsOriginAndTrace() {
        LogFormatter formatter = new LogFormatter();
        LogEntry entry = new LogEntry(0L, LogEntry.Level.ERROR, "Tag", "msg",
            "Foo.bar(Foo.java:12)", "java.lang.RuntimeException: x\n\tat Foo.bar(Foo.java:12)");
        String line = formatter.formatListenerLine(entry);
        assertTrue(line.contains("[ERROR/Tag] msg"));
        assertTrue(line.contains("(at Foo.bar(Foo.java:12))"));
        assertTrue(line.contains("RuntimeException: x"));
        assertTrue(formatter.formatCompact(entry).startsWith("E/Tag: msg"));
    }

    @Test
    public void sinkFailureDoesNotStopOtherSinks() {
        List<LogEntry> seen = new ArrayList<>();
        CoodaLog log = CoodaLog.debug();
        log.addSink(entry -> { throw new RuntimeException("bad sink"); });
        log.addSink(seen::add);
        log.info("T", "still delivered");
        assertEquals(1, seen.size());
    }
}
