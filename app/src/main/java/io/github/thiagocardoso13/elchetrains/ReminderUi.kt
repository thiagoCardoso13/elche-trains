package io.github.thiagocardoso13.elchetrains

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.time.Instant

/** Asks how long before [departure] to warn, and the notification permission if needed. */
@Composable
fun ReminderDialog(route: Route, departure: Instant, now: Instant, onSet: (Reminder) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var chosen by remember { mutableStateOf<Reminder?>(null) }
    var refused by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val reminder = chosen
        if (granted && reminder != null) onSet(reminder) else refused = true
    }

    fun choose(reminder: Reminder) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) {
            onSet(reminder)
        } else {
            chosen = reminder
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.reminder_dialog, clock(departure.atZone(MADRID)))) },
        text = {
            Column {
                val choices = Reminder.leadChoices(departure, now)
                if (choices.isEmpty()) Text(stringResource(R.string.reminder_too_late))
                choices.forEach { minutes ->
                    TextButton(onClick = { choose(Reminder(route, departure, minutes)) }) {
                        Text(stringResource(R.string.minutes_before, minutes))
                    }
                }
                if (refused) {
                    Text(stringResource(R.string.notifications_refused), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
    )
}

/** The pending reminder, with a way to cancel it and to make it punctual. */
@Composable
fun ReminderStatus(reminder: Reminder, exact: Boolean, onCancel: () -> Unit) {
    val context = LocalContext.current
    Column {
        Text(
            stringResource(
                R.string.reminder_status,
                clock(reminder.fireAt.atZone(MADRID)),
                clock(reminder.departure.atZone(MADRID)),
                reminder.route.label,
            ),
        )
        if (!exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Text(stringResource(R.string.reminder_inexact), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                )
            }) { Text(stringResource(R.string.allow_exact)) }
        }
        TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel_reminder)) }
        HorizontalDivider()
    }
}
