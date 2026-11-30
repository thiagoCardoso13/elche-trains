# Elche trains

Android app (Kotlin, Jetpack Compose) for the Cercanías C1 trains between Elche and Alicante.

**Work in progress:** for now the app only lists the stations. See the [plan](docs/PLAN.md).

## Build

Needs JDK 21 and the Android SDK (platform 37).

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Timetable data: Renfe Data, CC BY 4.0. This project is not affiliated with Renfe.
