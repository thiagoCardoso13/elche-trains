package io.github.thiagocardoso13.elchetrains

import io.github.thiagocardoso13.elchetrains.Station.ALICANTE
import io.github.thiagocardoso13.elchetrains.Station.ELCHE_PARC
import io.github.thiagocardoso13.elchetrains.Station.TORRELLANO
import java.io.File
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableTest {
    private fun madrid(text: String) = LocalDateTime.parse(text).atZone(MADRID).toInstant()

    private fun seconds(hours: Int, minutes: Int = 0) = hours * 3600 + minutes * 60

    private fun trip(id: String, service: String, departs: Int, arrives: Int) =
        "T,$id,$service,62103:$departs:$departs;60911:$arrives:$arrives"

    // 2026-12-01 is a Tuesday.
    private val timetable = Timetable.parse(
        listOf(
            "V,20261201,20261202",
            "S,TUE,0100000,20261201,20261201",
            "S,WED,0010000,20261202,20261202",
            trip("morning", "TUE", seconds(8), seconds(8, 30)),
            trip("night", "TUE", seconds(24, 10), seconds(24, 40)),
            trip("tomorrow", "WED", seconds(7), seconds(7, 30)),
        ).joinToString("\n"),
    )

    private fun ids(after: String) =
        timetable.nextDepartures(ELCHE_PARC, ALICANTE, madrid(after)).map { it.tripId }

    @Test
    fun listsTrainsInOrderIncludingTheNextDay() {
        assertEquals(listOf("morning", "night", "tomorrow"), ids("2026-12-01T07:00"))
    }

    @Test
    fun includesATrainLeavingRightNowButNotOneThatLeft() {
        assertEquals("morning", ids("2026-12-01T08:00").first())
        assertEquals("night", ids("2026-12-01T08:01").first())
    }

    @Test
    fun findsATripOfThePreviousServiceDayAfterMidnight() {
        val first = timetable.nextDepartures(ELCHE_PARC, ALICANTE, madrid("2026-12-02T00:05")).first()
        assertEquals("night", first.tripId)
        assertEquals(madrid("2026-12-02T00:10"), first.departure.toInstant())
    }

    @Test
    fun ignoresTheOppositeDirectionAndStationsNotServed() {
        val now = madrid("2026-12-01T00:00")
        assertTrue(timetable.nextDepartures(ALICANTE, ELCHE_PARC, now).isEmpty())
        assertTrue(timetable.nextDepartures(ELCHE_PARC, TORRELLANO, now).isEmpty())
    }

    @Test
    fun expiresAfterItsLastDate() {
        assertFalse(timetable.isExpired(madrid("2026-12-02T23:59")))
        assertTrue(timetable.isExpired(madrid("2026-12-03T00:00")))
    }

    @Test
    fun keepsWallClockTimesOnTheDaysTheClocksChange() {
        for (day in listOf("2027-03-28", "2026-10-25")) {
            val compact = day.replace("-", "")
            val changing = Timetable.parse(
                "V,$compact,$compact\nS,X,0000001,$compact,$compact\n" +
                    trip("t", "X", seconds(8), seconds(9)),
            )
            val first = changing.nextDepartures(ELCHE_PARC, ALICANTE, madrid("${day}T05:00")).first()
            assertEquals(day, madrid("${day}T08:00"), first.departure.toInstant())
        }
    }

    @Test
    fun readsTheBundledFileAndFindsTrainsBothWays() {
        val bundled = Timetable.parse(File("src/main/assets/timetable.txt").readText())
        // The file is replaced regularly, so only check what holds for any version of it.
        val start = bundled.firstDate.atStartOfDay(MADRID).toInstant()
        for (elche in listOf(ELCHE_PARC, Station.ELCHE_CARRUS)) {
            assertFalse(bundled.nextDepartures(elche, ALICANTE, start).isEmpty())
            assertFalse(bundled.nextDepartures(ALICANTE, elche, start).isEmpty())
        }
    }
}
