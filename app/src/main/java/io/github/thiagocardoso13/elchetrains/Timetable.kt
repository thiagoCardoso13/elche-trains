package io.github.thiagocardoso13.elchetrains

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

val MADRID: ZoneId = ZoneId.of("Europe/Madrid")

data class Departure(val tripId: String, val departure: ZonedDateTime, val arrival: ZonedDateTime)

/** The C1 timetable produced by tools/filter_gtfs.py. */
class Timetable private constructor(
    val firstDate: LocalDate,
    val lastDate: LocalDate,
    private val services: Map<String, Service>,
    private val trips: List<Trip>,
) {
    private class Service(val weekdays: String, val start: LocalDate, val end: LocalDate) {
        fun runsOn(date: LocalDate) =
            date >= start && date <= end && weekdays[date.dayOfWeek.value - 1] == '1'
    }

    val tripCount get() = trips.size

    private class Call(val stopId: String, val arrival: Long, val departure: Long)

    private class Trip(val id: String, val serviceId: String, val calls: List<Call>)

    /** True when the timetable no longer says anything about this moment. */
    fun isExpired(now: Instant) = now.atZone(MADRID).toLocalDate() > lastDate

    /**
     * Next direct trains from [from] to [to] leaving at [after] or later. Looks at the service
     * day before (trips past midnight), the same day and the next one.
     */
    fun nextDepartures(from: Station, to: Station, after: Instant, limit: Int = 5): List<Departure> {
        val today = after.atZone(MADRID).toLocalDate()
        return (-1L..1L)
            .flatMap { departuresOn(today.plusDays(it), from, to) }
            .filter { !it.departure.toInstant().isBefore(after) }
            .sortedBy { it.departure.toInstant() }
            .take(limit)
    }

    private fun departuresOn(date: LocalDate, from: Station, to: Station): List<Departure> {
        // GTFS counts from "noon minus 12 hours", which is not midnight when the clocks change.
        val start = ZonedDateTime.of(date, LocalTime.NOON, MADRID).toInstant().minusSeconds(12 * 3600)
        fun at(seconds: Long) = start.plusSeconds(seconds).atZone(MADRID)

        return trips.filter { services.getValue(it.serviceId).runsOn(date) }.mapNotNull { trip ->
            val origin = trip.calls.indexOfFirst { it.stopId == from.stopId }
            val destination = trip.calls.indexOfFirst { it.stopId == to.stopId }
            if (origin < 0 || destination <= origin) {
                null
            } else {
                Departure(trip.id, at(trip.calls[origin].departure), at(trip.calls[destination].arrival))
            }
        }
    }

    companion object {
        fun parse(text: String): Timetable {
            var validity: Pair<LocalDate, LocalDate>? = null
            val services = mutableMapOf<String, Service>()
            val trips = mutableListOf<Trip>()
            for (line in text.lineSequence().filter { it.isNotBlank() }) {
                val fields = line.split(',')
                when (fields[0]) {
                    "V" -> validity = date(fields[1]) to date(fields[2])
                    "S" -> services[fields[1]] = Service(fields[2], date(fields[3]), date(fields[4]))
                    "T" -> trips += Trip(fields[1], fields[2], fields[3].split(';').map(::call))
                    else -> throw IllegalArgumentException("Unknown record: $line")
                }
            }
            val (first, last) = requireNotNull(validity) { "Timetable without validity record" }
            require(trips.all { it.serviceId in services }) { "Trip with unknown service" }
            return Timetable(first, last, services, trips)
        }

        private fun date(text: String) = LocalDate.parse(text, DateTimeFormatter.BASIC_ISO_DATE)

        private fun call(text: String): Call {
            val (stop, arrival, departure) = text.split(':')
            return Call(stop, arrival.toLong(), departure.toLong())
        }
    }
}
