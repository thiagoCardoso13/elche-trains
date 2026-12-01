package io.github.thiagocardoso13.elchetrains

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.Duration
import java.time.Instant

/** What Renfe's GTFS-Realtime feed says about one trip. */
data class LiveTrip(val delaySeconds: Long?, val cancelled: Boolean, val skippedStops: Set<String>)

/** Delays by trip id, as published at [publishedAt]. */
data class LiveTrips(val publishedAt: Instant, val trips: Map<String, LiveTrip>) {
    /** Old delays are worse than none: they look current. */
    fun isStale(now: Instant) = Duration.between(publishedAt, now) > MAX_AGE

    private companion object {
        val MAX_AGE: Duration = Duration.ofMinutes(3)
    }
}

/** A notice from Renfe. Some stay in the feed for hours or months, so show how old it is. */
data class Alert(val text: String, val since: Instant?)

sealed interface Status {
    /** The feed says nothing about this train, which does not mean it is on time. */
    data object Unknown : Status

    data object Cancelled : Status

    data class Reported(val delaySeconds: Long) : Status {
        /** Whole minutes late; zero when on time or early. */
        val minutesLate get() = (delaySeconds / 60).coerceAtLeast(0)
    }
}

data class Upcoming(val departure: Departure, val status: Status) {
    /** When to expect it. An early train is still shown at its timetable time. */
    val expected: Instant
        get() = departure.departure.toInstant()
            .plusSeconds((status as? Status.Reported)?.delaySeconds?.coerceAtLeast(0) ?: 0)
}

fun statusOf(live: LiveTrip?, route: Route): Status = when {
    live == null -> Status.Unknown
    live.cancelled || route.from.stopId in live.skippedStops || route.to.stopId in live.skippedStops ->
        Status.Cancelled
    live.delaySeconds != null -> Status.Reported(live.delaySeconds)
    else -> Status.Unknown
}

/** Next trains, keeping the late ones that should have left but have not yet. */
fun upcoming(timetable: Timetable, route: Route, now: Instant, live: LiveTrips?, limit: Int): List<Upcoming> {
    val fresh = live?.takeUnless { it.isStale(now) }
    val late = timetable.nextDepartures(route.from, route.to, now.minus(Duration.ofHours(2)), Int.MAX_VALUE)
    val ahead = timetable.nextDepartures(route.from, route.to, now, Int.MAX_VALUE)
    return (late + ahead)
        .distinct()
        .map { Upcoming(it, statusOf(fresh?.trips?.get(it.tripId), route)) }
        .filter { !it.expected.isBefore(now) }
        .sortedBy { it.departure.departure.toInstant() }
        .take(limit)
}

fun parseTripUpdates(json: String): LiveTrips {
    val root = JsonParser.parseString(json).asJsonObject
    val published = Instant.ofEpochSecond(root.obj("header")!!.get("timestamp").asLong)
    val trips = root.objects("entity").mapNotNull { entity ->
        val update = entity.obj("tripUpdate") ?: return@mapNotNull null
        val trip = update.obj("trip") ?: return@mapNotNull null
        val id = trip.string("tripId") ?: return@mapNotNull null
        val stops = update.objects("stopTimeUpdate")
        val delay = update.get("delay")?.asLong
            ?: stops.firstNotNullOfOrNull { it.obj("arrival")?.get("delay")?.asLong }
        val skipped = stops.filter { it.string("scheduleRelationship") == "SKIPPED" }
            .mapNotNull { it.string("stopId") }
            .toSet()
        id to LiveTrip(delay, trip.string("scheduleRelationship") == "CANCELED", skipped)
    }
    return LiveTrips(published, trips.toMap())
}

/** Renfe's route ids for line C1 between Alicante and Murcia, one per direction. */
private val ROUTE_IDS = setOf("41T0001C1", "41T0002C1")

/** Texts of the alerts about this line or our stations that apply at [now], in Spanish. */
fun parseAlerts(json: String, now: Instant): List<Alert> {
    val stops = Station.entries.filter { it != Station.ALICANTE }.map { it.stopId }.toSet()
    return JsonParser.parseString(json).asJsonObject.objects("entity").mapNotNull { entity ->
        val alert = entity.obj("alert") ?: return@mapNotNull null
        // Alicante is also used by other lines, so a notice about that station alone is left out.
        val ours = alert.objects("informedEntity").any {
            it.string("routeId") in ROUTE_IDS || it.string("stopId") in stops
        }
        val periods = alert.objects("activePeriod")
        val active = periods.isEmpty() || periods.any {
            val start = it.get("start")?.asLong ?: 0
            val end = it.get("end")?.asLong ?: Long.MAX_VALUE
            now.epochSecond in start..end
        }
        if (!ours || !active) return@mapNotNull null
        val texts = alert.obj("descriptionText")?.objects("translation").orEmpty()
        val text = (texts.firstOrNull { it.string("language") == "es" } ?: texts.firstOrNull())?.string("text")
        val since = periods.firstNotNullOfOrNull { it.get("start")?.asLong }
        text?.let { Alert(it.trim(), since?.let(Instant::ofEpochSecond)) }
    }.distinctBy { it.text }
}

private fun JsonObject.obj(name: String): JsonObject? = get(name)?.takeIf { it.isJsonObject }?.asJsonObject

private fun JsonObject.objects(name: String): List<JsonObject> =
    get(name)?.takeIf { it.isJsonArray }?.asJsonArray?.map { it.asJsonObject }.orEmpty()

private fun JsonObject.string(name: String): String? = get(name)?.takeIf { it.isJsonPrimitive }?.asString
