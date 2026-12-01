package io.github.thiagocardoso13.elchetrains

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val DEPARTURES_SHOWN = 12

@Composable
fun TrainsScreen(store: RouteStore) {
    val assets = LocalContext.current.assets
    val timetable by produceState<Timetable?>(null) {
        value = withContext(Dispatchers.IO) {
            Timetable.parse(assets.open("timetable.txt").bufferedReader().use { it.readText() })
        }
    }
    var route by remember { mutableStateOf(store.current) }
    var favourites by remember { mutableStateOf(store.favourites) }
    var now by remember { mutableStateOf(Instant.now()) }
    val context = LocalContext.current.applicationContext
    val reminders = remember { Reminders(context) }
    var reminder by remember { mutableStateOf(reminders.current) }
    var exact by remember { mutableStateOf(reminders.canBeExact) }
    var picked by remember { mutableStateOf<Instant?>(null) }
    var live by remember { mutableStateOf<LiveTrips?>(null) }
    var alerts by remember { mutableStateOf(emptyList<Alert>()) }
    var liveFailed by remember { mutableStateOf(false) }
    val owner = LocalActivity.current as ComponentActivity
    // Renfe is only asked while the screen is visible.
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val trips = LiveClient.trips()
                if (trips != null) live = trips
                liveFailed = trips == null
                alerts = LiveClient.alerts() ?: emptyList()
                delay(30_000)
            }
        }
    }
    LaunchedEffect(Unit) {
        // Sets the alarm again in case the app had been force-stopped, which clears it.
        reminders.refresh()
        while (true) {
            now = Instant.now()
            // Picks up a reminder that went off, or a permission changed in the settings.
            reminder = reminders.current
            exact = reminders.canBeExact
            delay(5_000)
        }
    }

    fun show(chosen: Route) {
        route = chosen
        store.current = chosen
    }

    picked?.let { departure ->
        ReminderDialog(
            route, departure, now,
            onSet = {
                reminders.set(it)
                reminder = reminders.current
                picked = null
            },
            onClose = { picked = null },
        )
    }

    Scaffold { insets ->
        LazyColumn(
            Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        ) {
            item {
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)

                    StationPicker(stringResource(R.string.from), route.from) { show(route.withFrom(it)) }
                    StationPicker(stringResource(R.string.to), route.to) { show(route.withTo(it)) }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { show(route.swapped()) }) { Text(stringResource(R.string.swap)) }
                        val saved = route in favourites
                        TextButton(onClick = {
                            favourites = if (saved) favourites - route else favourites + route
                            store.favourites = favourites
                        }) {
                            Text(stringResource(if (saved) R.string.remove_favourite else R.string.add_favourite))
                        }
                    }

                    if (favourites.isNotEmpty()) {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            favourites.sortedBy { it.label }.forEach {
                                FilterChip(selected = it == route, onClick = { show(it) }, label = { Text(it.label) })
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    reminder?.let {
                        ReminderStatus(it, exact) {
                            reminders.cancel()
                            reminder = null
                        }
                    }
                    alerts.forEach {
                        Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                it.since?.let { since ->
                                    Text(
                                        stringResource(R.string.alert_since, dateTime(since)),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                Text(it.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (live?.isStale(now) == true || (live == null && liveFailed)) {
                        Text(stringResource(R.string.live_unavailable), color = MaterialTheme.colorScheme.error)
                    }
                    Text(stringResource(R.string.tap_to_remind), style = MaterialTheme.typography.bodySmall)
                }
            }
            timetable?.let { departures(it, route, now, live, reminder) { departure -> picked = departure } }
            item {
                Text(
                    stringResource(R.string.attribution),
                    Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun StationPicker(label: String, selected: Station, onSelect: (Station) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Box(Modifier.weight(4f)) {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text("${selected.displayName} ▾")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                Station.entries.forEach { station ->
                    DropdownMenuItem(
                        text = { Text(station.displayName) },
                        onClick = {
                            open = false
                            onSelect(station)
                        },
                    )
                }
            }
        }
    }
}

private fun LazyListScope.departures(
    timetable: Timetable,
    route: Route,
    now: Instant,
    live: LiveTrips?,
    reminder: Reminder?,
    onPick: (Instant) -> Unit,
) {
    if (timetable.isExpired(now)) {
        item { Text(stringResource(R.string.timetable_expired, timetable.lastDate.toString())) }
        return
    }
    val trains = upcoming(timetable, route, now, live, DEPARTURES_SHOWN)
    if (trains.isEmpty()) {
        item { Text(stringResource(R.string.no_trains)) }
        return
    }
    items(trains, key = { "${it.departure.tripId} ${it.departure.departure}" }) { train ->
        val departure = train.departure
        val scheduled = departure.departure.toInstant()
        val reminded = reminder?.isFor(route, scheduled) == true
        Row(
            Modifier.fillMaxWidth().clickable { onPick(scheduled) }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    clock(departure.departure) + if (reminded) "  🔔" else "",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    stringResource(R.string.arrives, clock(departure.arrival)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (train.status != Status.Cancelled) Text(waitLabel(train.expected.atZone(MADRID), now))
                StatusLabel(train)
                Text(dayLabel(departure.departure, now), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun StatusLabel(train: Upcoming) {
    when (val status = train.status) {
        Status.Unknown -> Unit
        Status.Cancelled -> Text(stringResource(R.string.cancelled), color = MaterialTheme.colorScheme.error)
        is Status.Reported -> if (status.minutesLate > 0) {
            Text(
                stringResource(R.string.late, status.minutesLate.toInt(), clock(train.expected.atZone(MADRID))),
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            Text(stringResource(R.string.on_time), color = MaterialTheme.colorScheme.primary)
        }
    }
}
