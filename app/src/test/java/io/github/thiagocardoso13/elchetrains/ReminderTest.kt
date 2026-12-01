package io.github.thiagocardoso13.elchetrains

import io.github.thiagocardoso13.elchetrains.Reminder.Action
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTest {
    private val departure = Instant.parse("2026-12-01T06:44:00Z")
    private val reminder = Reminder(Route.DEFAULT, departure, 10)

    private fun minutesBefore(minutes: Long) = departure.minusSeconds(minutes * 60)

    @Test
    fun waitsThenNotifiesThenIsDropped() {
        assertEquals(Action.WAIT, reminder.actionAt(minutesBefore(11)))
        assertEquals(Action.NOTIFY, reminder.actionAt(minutesBefore(10)))
        assertEquals(Action.NOTIFY, reminder.actionAt(minutesBefore(1)))
        assertEquals(Action.DROP, reminder.actionAt(departure))
    }

    @Test
    fun offersOnlyNoticesStillInTheFuture() {
        assertEquals(listOf(5, 10, 15, 30, 45), Reminder.leadChoices(departure, minutesBefore(60)))
        assertEquals(listOf(5, 10), Reminder.leadChoices(departure, minutesBefore(15)))
        assertEquals(emptyList<Int>(), Reminder.leadChoices(departure, minutesBefore(5)))
    }

    @Test
    fun survivesBeingStoredAndIgnoresBrokenText() {
        assertEquals(reminder, Reminder.decode(reminder.encode()))
        for (text in listOf("", "62103>60911|1", "x>y|1|5", "62103>60911|soon|5", "62103>60911|1|x")) {
            assertNull(text, Reminder.decode(text))
        }
    }
}
