package io.github.thiagocardoso13.elchetrains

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
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            delay(5_000)
        }
    }

    fun show(chosen: Route) {
        route = chosen
        store.current = chosen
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
                }
            }
            timetable?.let { departures(it, route, now) }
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

private fun LazyListScope.departures(timetable: Timetable, route: Route, now: Instant) {
    if (timetable.isExpired(now)) {
        item { Text(stringResource(R.string.timetable_expired, timetable.lastDate.toString())) }
        return
    }
    val departures = timetable.nextDepartures(route.from, route.to, now, DEPARTURES_SHOWN)
    if (departures.isEmpty()) {
        item { Text(stringResource(R.string.no_trains)) }
        return
    }
    items(departures, key = { "${it.tripId} ${it.departure}" }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(clock(it.departure), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.arrives, clock(it.arrival)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(waitLabel(it.departure, now))
                Text(dayLabel(it.departure, now), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
