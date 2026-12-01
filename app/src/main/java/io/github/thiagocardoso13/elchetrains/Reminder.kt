package io.github.thiagocardoso13.elchetrains

import java.time.Instant

/** A "time to leave" notice for one train. The app keeps at most one. */
data class Reminder(val route: Route, val departure: Instant, val leadMinutes: Int) {
    val fireAt: Instant get() = departure.minusSeconds(leadMinutes * 60L)

    fun isFor(route: Route, departure: Instant) = this.route == route && this.departure == departure

    /** What to do with a stored reminder: on a new alarm, after a restart or when one goes off. */
    fun actionAt(now: Instant): Action = when {
        !now.isBefore(departure) -> Action.DROP
        now.isBefore(fireAt) -> Action.WAIT
        else -> Action.NOTIFY
    }

    enum class Action { WAIT, NOTIFY, DROP }

    fun encode() = "${route.encode()}|${departure.epochSecond}|$leadMinutes"

    companion object {
        private val LEAD_CHOICES = listOf(5, 10, 15, 30, 45)

        /** The advance notices that would still go off in the future. */
        fun leadChoices(departure: Instant, now: Instant) =
            LEAD_CHOICES.filter { departure.minusSeconds(it * 60L).isAfter(now) }

        fun decode(text: String): Reminder? {
            val fields = text.split('|')
            if (fields.size != 3) return null
            val route = Route.decode(fields[0]) ?: return null
            val departure = fields[1].toLongOrNull() ?: return null
            val lead = fields[2].toIntOrNull() ?: return null
            return Reminder(route, Instant.ofEpochSecond(departure), lead)
        }
    }
}
