package io.github.thiagocardoso13.elchetrains

import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableStoreTest {
    private val today = LocalDate.of(2026, 12, 10)

    private fun timetable(first: String, last: String, trip: String = "t1") =
        "V,$first,$last\nS,a,1111111,$first,$last\nT,$trip,a,62103:100:100;60911:200:200\n"

    private val current = timetable("20261130", "20261229")

    @Test
    fun readsTheBundledFile() {
        assertNotNull(readTimetable(File("src/main/assets/timetable.txt").readText()))
    }

    @Test
    fun rejectsWhatIsNotATimetable() {
        assertNull(readTimetable("<html>Not found</html>"))
        assertNull(readTimetable(""))
        assertNull(readTimetable("V,20261130,20261229\n"))
        assertNull(readTimetable(current.dropLast(30)))
    }

    @Test
    fun replacesWithAFileThatReachesFurtherOrWasCorrected() {
        assertTrue(shouldReplace(current, timetable("20261207", "20270105"), today))
        assertTrue(shouldReplace(current, timetable("20261130", "20261229", trip = "t2"), today))
    }

    @Test
    fun keepsTheCurrentFileOtherwise() {
        assertFalse(shouldReplace(current, current, today))
        assertFalse(shouldReplace(current, timetable("20261123", "20261222"), today))
        // Starts after today: using it would leave today without trains.
        assertFalse(shouldReplace(current, timetable("20261214", "20270112"), today))
        assertFalse(shouldReplace(current, "404: Not Found", today))
    }

    @Test
    fun picksTheFileThatReachesFurther() {
        val later = timetable("20261207", "20270105")
        assertEquals(current, newest(current, null))
        assertEquals(current, newest(current, "broken"))
        assertEquals(later, newest(current, later))
        assertEquals(later, newest(later, current))
    }
}
