package io.github.thiagocardoso13.elchetrains

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold { insets ->
                    Column(Modifier.padding(insets).padding(24.dp)) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                        NextTrains(Station.ELCHE_PARC, Station.ALICANTE)
                    }
                }
            }
        }
    }
}

/** Temporary view of one fixed route, until the station choice of phase 2. */
@Composable
private fun NextTrains(from: Station, to: Station) {
    val assets = LocalContext.current.assets
    val timetable by produceState<Timetable?>(null) {
        value = withContext(Dispatchers.IO) {
            Timetable.parse(assets.open("timetable.txt").bufferedReader().use { it.readText() })
        }
    }
    val loaded = timetable ?: return
    val now = Instant.now()
    Text("${from.displayName} → ${to.displayName}", style = MaterialTheme.typography.titleMedium)
    if (loaded.isExpired(now)) {
        Text(stringResource(R.string.timetable_expired, loaded.lastDate.toString()))
        return
    }
    val departures = loaded.nextDepartures(from, to, now)
    if (departures.isEmpty()) Text(stringResource(R.string.no_trains))
    val clock = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.ENGLISH)
    departures.forEach { Text("${it.departure.format(clock)} – ${it.arrival.format(clock)}") }
}
