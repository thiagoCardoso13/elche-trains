package io.github.thiagocardoso13.elchetrains

import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val WEEKDAY = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)

fun clock(time: ZonedDateTime): String = time.format(CLOCK)

private val DATE_TIME = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH)

fun dateTime(instant: Instant): String = instant.atZone(MADRID).format(DATE_TIME)

/** "Today", "Tomorrow" or the weekday, as seen from [now] in Madrid. */
fun dayLabel(time: ZonedDateTime, now: Instant): String {
    val today = now.atZone(MADRID).toLocalDate()
    return when (time.toLocalDate()) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> time.format(WEEKDAY)
    }
}

/** Time left, rounded down so the app never suggests there is more time than there is. */
fun waitLabel(departure: ZonedDateTime, now: Instant): String {
    val minutes = Duration.between(now, departure.toInstant()).toMinutes()
    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "in $minutes min"
        else -> "in ${minutes / 60} h ${"%02d".format(Locale.ENGLISH, minutes % 60)} min"
    }
}
