# Elche trains

Android app (Kotlin, Jetpack Compose) for the Cercanías C1 trains between Elche and Alicante.

**Work in progress:** for now the app shows the next trains from Elche-Parc to Alicante,
from a timetable bundled at build time. See the [plan](docs/PLAN.md).

## Timetable

A weekly workflow reduces Renfe's national feed to line C1 with
[tools/filter_gtfs.py](tools/filter_gtfs.py). Each version covers about 30 days.

## Build

Needs JDK 21 and the Android SDK (platform 37).

```bash
python3 -m unittest discover -s tools
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Timetable data: Renfe Data, CC BY 4.0. This project is not affiliated with Renfe.
