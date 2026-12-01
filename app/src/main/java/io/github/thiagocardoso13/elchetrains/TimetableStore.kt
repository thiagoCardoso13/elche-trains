package io.github.thiagocardoso13.elchetrains

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The file the weekly workflow keeps up to date in the repository. */
private const val TIMETABLE_URL =
    "https://raw.githubusercontent.com/thiagoCardoso13/elche-trains/main/app/src/main/assets/timetable.txt"

private val CHECK_EVERY: Duration = Duration.ofDays(1)

/** Null when [text] is not a timetable with trains in it, for example an error page. */
fun readTimetable(text: String): Timetable? = try {
    Timetable.parse(text).takeIf { it.tripCount > 0 }
} catch (e: RuntimeException) {
    null
}

/** The downloaded file, unless the one that came with the app reaches further (after an app update). */
fun newest(bundled: String, downloaded: String?): String {
    val other = downloaded?.let(::readTimetable) ?: return bundled
    val own = readTimetable(bundled) ?: return downloaded
    return if (other.lastDate >= own.lastDate) downloaded else bundled
}

/** Whether a download should replace [current]: it must cover [today] and reach at least as far. */
fun shouldReplace(current: String, candidate: String, today: LocalDate): Boolean {
    if (candidate == current) return false
    val new = readTimetable(candidate) ?: return false
    val old = readTimetable(current)
    return today >= new.firstDate && today <= new.lastDate && (old == null || new.lastDate >= old.lastDate)
}

/** The timetable in use: bundled with the app, then kept up to date by download. */
class TimetableStore(private val context: Context) {
    private val file = File(context.filesDir, "timetable.txt")
    private val preferences = context.getSharedPreferences("timetable", Context.MODE_PRIVATE)

    suspend fun load(): Timetable = withContext(Dispatchers.IO) { Timetable.parse(text()) }

    /** Looks for a newer file at most once a day. Returns it, or null when nothing changed. */
    suspend fun update(now: Instant = Instant.now()): Timetable? = withContext(Dispatchers.IO) {
        val since = now.toEpochMilli() - preferences.getLong("checked", 0)
        if (since in 0 until CHECK_EVERY.toMillis()) return@withContext null
        try {
            // A failed download is not counted, so it is tried again the next time.
            val candidate = download() ?: return@withContext null
            preferences.edit().putLong("checked", now.toEpochMilli()).apply()
            if (!shouldReplace(text(), candidate, now.atZone(MADRID).toLocalDate())) return@withContext null
            // Written aside and renamed, so that an interrupted write leaves the old file.
            val part = File(context.filesDir, "timetable.part")
            part.writeText(candidate)
            if (part.renameTo(file)) Timetable.parse(candidate) else null
        } catch (e: IOException) {
            null
        }
    }

    private fun text(): String {
        val bundled = context.assets.open("timetable.txt").bufferedReader().use { it.readText() }
        return newest(bundled, if (file.exists()) file.readText() else null)
    }

    private fun download(): String? {
        val connection = URL(TIMETABLE_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                connection.inputStream.bufferedReader().use { it.readText() }
            }
        } finally {
            connection.disconnect()
        }
    }
}
