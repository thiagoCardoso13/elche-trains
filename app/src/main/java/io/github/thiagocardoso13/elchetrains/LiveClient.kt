package io.github.thiagocardoso13.elchetrains

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Downloads Renfe's real-time feeds. Each call returns null when it could not be read. */
object LiveClient {
    private const val BASE = "https://gtfsrt.renfe.com/"

    suspend fun trips(): LiveTrips? = read("trip_updates.json", ::parseTripUpdates)

    suspend fun alerts(): List<Alert>? = read("alerts.json") { parseAlerts(it, Instant.now()) }

    private suspend fun <T> read(file: String, parse: (String) -> T): T? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(BASE + file).openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    null
                } else {
                    parse(connection.inputStream.bufferedReader().use { it.readText() })
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            // A feed in an unexpected shape must not take the timetable down with it.
            null
        }
    }
}
