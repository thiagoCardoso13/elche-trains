package io.github.thiagocardoso13.elchetrains

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LabelsTest {
    private fun at(text: String) = LocalDateTime.parse(text).atZone(MADRID)

    private val now = at("2026-12-01T23:00:30").toInstant()

    @Test
    fun namesTheDayInMadrid() {
        assertEquals("Today", dayLabel(at("2026-12-01T23:30"), now))
        assertEquals("Tomorrow", dayLabel(at("2026-12-02T06:00"), now))
        assertEquals("Thursday", dayLabel(at("2026-12-03T06:00"), now))
    }

    @Test
    fun roundsTheWaitDown() {
        assertEquals("now", waitLabel(at("2026-12-01T23:01"), now))
        assertEquals("in 59 min", waitLabel(at("2026-12-01T23:59:59"), now))
        assertEquals("in 1 h 04 min", waitLabel(at("2026-12-02T00:05"), now))
    }
}
