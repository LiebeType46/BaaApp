package org.baanet.baaapp.common;

import org.junit.Test;

import static org.junit.Assert.*;

public class PostTimestampTest {
    @Test
    public void acceptsBothFormatsAndIncludesBothBoundaries() {
        var from = PostTimestamp.parse("2026/12/10 08:00:00");
        var to = PostTimestamp.parse("2026-12-10 09:00:00");
        assertNotNull(from);
        assertNotNull(to);
        assertTrue(PostTimestamp.isWithin("2026-12-10 08:00:00", from, to));
        assertTrue(PostTimestamp.isWithin("2026/12/10 09:00:00", from, to));
        assertFalse(PostTimestamp.isWithin("2026/12/10 09:00:01", null, to));
        assertFalse(PostTimestamp.isWithin("2026-12-10 07:59:59", from, null));
    }

    @Test
    public void rejectsInvalidAndPartialTimestamps() {
        assertNull(PostTimestamp.parse("2026/02/29 12:00:00"));
        assertNull(PostTimestamp.parse("2026/12/10 12:00:00 extra"));
        assertFalse(PostTimestamp.isWithin(null, PostTimestamp.parse("2026-12-10 00:00:00"), null));
        assertTrue(PostTimestamp.isWithin(null, null, null));
    }
}
