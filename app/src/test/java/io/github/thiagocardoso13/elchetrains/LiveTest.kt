package io.github.thiagocardoso13.elchetrains

import java.time.Instant
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveTest {
    private fun madrid(text: String) = LocalDateTime.parse(text).atZone(MADRID).toInstant()

    private fun seconds(hours: Int, minutes: Int = 0) = hours * 3600 + minutes * 60

    private fun trip(id: String, departs: Int) =
        "T,$id,S,62103:$departs:$departs;60911:${departs + 1800}:${departs + 1800}"

    private val timetable = Timetable.parse(
        listOf("V,20261201,20261201", "S,S,0100000,20261201,20261201", trip("early", seconds(8)), trip("later", seconds(9)))
            .joinToString("\n"),
    )

    private val now = madrid("2026-12-01T08:05")

    private fun live(vararg trips: Pair<String, LiveTrip>, at: Instant = now) = LiveTrips(at, trips.toMap())

    private fun late(seconds: Long) = LiveTrip(seconds, false, emptySet())

    private fun next(live: LiveTrips?) = upcoming(timetable, Route.DEFAULT, now, live, 5)

    @Test
    fun keepsALateTrainThatHasNotLeftYet() {
        val trains = next(live("early" to late(600)))
        assertEquals(listOf("early", "later"), trains.map { it.departure.tripId })
        assertEquals(madrid("2026-12-01T08:10"), trains.first().expected)
        assertEquals(10L, (trains.first().status as Status.Reported).minutesLate)
    }

    @Test
    fun saysNothingAboutTrainsMissingFromTheFeed() {
        assertEquals(listOf(Status.Unknown), next(live()).map { it.status })
        assertEquals(listOf("later"), next(null).map { it.departure.tripId })
    }

    @Test
    fun ignoresStaleDelays() {
        val old = live("early" to late(600), at = now.minusSeconds(600))
        assertEquals(listOf("later"), next(old).map { it.departure.tripId })
    }

    @Test
    fun marksCancelledTrainsAndSkippedStops() {
        assertEquals(Status.Cancelled, next(live("later" to LiveTrip(null, true, emptySet()))).single().status)
        assertEquals(Status.Cancelled, statusOf(LiveTrip(0, false, setOf("62103")), Route.DEFAULT))
        assertEquals(Status.Reported(0), statusOf(LiveTrip(0, false, setOf("62001")), Route.DEFAULT))
    }

    @Test
    fun readsTripUpdates() {
        val parsed = parseTripUpdates(
            """{"header":{"gtfsRealtimeVersion":"2.0","timestamp":"1796062025"},"entity":[
              {"id":"1","tripUpdate":{"trip":{"tripId":"A","scheduleRelationship":"SCHEDULED"},"delay":600}},
              {"id":"2","tripUpdate":{"trip":{"tripId":"B","scheduleRelationship":"CANCELED"}}},
              {"id":"3","tripUpdate":{"trip":{"tripId":"C"},"stopTimeUpdate":[
                {"stopId":"62103","scheduleRelationship":"SKIPPED"},
                {"stopId":"62102","arrival":{"delay":120,"time":"1796062665"}}]}}]}""",
        )
        assertEquals(Instant.ofEpochSecond(1796062025), parsed.publishedAt)
        assertEquals(late(600), parsed.trips["A"])
        assertTrue(parsed.trips.getValue("B").cancelled)
        assertEquals(LiveTrip(120, false, setOf("62103")), parsed.trips["C"])
        assertTrue(parseTripUpdates("""{"header":{"timestamp":"1"}}""").trips.isEmpty())
        assertFalse(parsed.isStale(parsed.publishedAt.plusSeconds(180)))
    }

    @Test
    fun keepsOnlyActiveAlertsAboutThisLine() {
        fun alert(entity: String, text: String, period: String = """{"start":"100"}""") =
            """{"alert":{"activePeriod":[$period],"informedEntity":[$entity],
              "descriptionText":{"translation":[{"text":"en","language":"en"},{"text":"$text","language":"es"}]}}}"""
        val json = """{"entity":[
            ${alert("""{"routeId":"41T0001C1"}""", "ours")},
            ${alert("""{"routeId":"41T0002C1"}""", "ours")},
            ${alert("""{"stopId":"62103"}""", "station")},
            ${alert("""{"stopId":"60911"}""", "shared station")},
            ${alert("""{"routeId":"10T0011C4"}""", "elsewhere")},
            ${alert("""{"routeId":"41T0001C1"}""", "over", """{"start":"100","end":"200"}""")}]}"""
        val since = Instant.ofEpochSecond(100)
        assertEquals(
            listOf(Alert("ours", since), Alert("station", since)),
            parseAlerts(json, Instant.ofEpochSecond(1000)),
        )
    }
}
