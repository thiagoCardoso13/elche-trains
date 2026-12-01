# Elche trains

Android app (Kotlin, Jetpack Compose) for the Cercanías C1 trains between Elche and Alicante.

**Work in progress:** the app shows the next trains between any two of the four stations
keeps favourite routes, can remind you when to leave and shows the delays
and notices Renfe publishes. Reminders do not follow delays. See the [plan](docs/PLAN.md).

## Timetable

A weekly workflow reduces Renfe's national feed to line C1 with
[tools/filter_gtfs.py](tools/filter_gtfs.py). Each version covers about 30 days. The app comes
with one, looks for a newer file in this repository once a day and keeps it for offline use.

## Build

Needs JDK 21 and the Android SDK (platform 37).

```bash
python3 -m unittest discover -s tools
./gradlew testDebugUnitTest lintDebug assembleDebug
```

For a release APK, signed with your own key (created on the first run, kept outside the
repository):

```bash
tools/sign_release.sh
```

Timetable data: Renfe Data, CC BY 4.0. This project is not affiliated with Renfe.
