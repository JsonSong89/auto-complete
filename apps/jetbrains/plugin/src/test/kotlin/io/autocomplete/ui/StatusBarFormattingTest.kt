package io.autocomplete.ui

import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StatusBarFormattingTest {
    @Test
    fun statusBarFormattingFormatsReadableLocalTimeInsteadOfEpochMs() {
        val now = Instant.parse("2026-08-01T10:00:00Z").toEpochMilli()
        val until = Instant.parse("2026-08-01T10:30:00Z").toEpochMilli()
        val formatted = StatusBarFormatting.formatSnoozeUntil(until, nowMs = now, zoneId = ZoneOffset.UTC)
        assertEquals("10:30 (30m)", formatted)
        assertFalse(formatted.contains(until.toString()))
    }
}
