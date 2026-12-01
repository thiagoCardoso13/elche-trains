# Elche Trains

[![CI](https://github.com/thiagoCardoso13/elche-trains/actions/workflows/ci.yml/badge.svg)](https://github.com/thiagoCardoso13/elche-trains/actions/workflows/ci.yml)

When is the next train from Elche to Alicante, and is it late? An Android app for the Cercanías C1
line, built with Kotlin and Jetpack Compose on Renfe's open data.

**[Download the APK](https://github.com/thiagoCardoso13/elche-trains/releases/latest)** (1.1 MB,
Android 8 or newer). Android asks you to allow installing apps from that source.

<img src="docs/demo.gif" width="320" alt="Next departures with a delayed train, swapping stations, saving a favourite and setting a reminder">

*Recorded on an emulator on 2026-12-01 with the real feeds of that moment.*

## What it does

- Next direct trains between Elche-Carrús, Elche-Parc, Torrellano and Alicante-Terminal, also
  without a connection.
- Favourite routes.
- A reminder when it is time to leave, set again after the phone restarts.
- Delays, cancellations and Renfe's notices about the line (in Spanish), when Renfe reports them.

## How it works

```
Renfe national timetable -> weekly GitHub Actions job -> C1 file (93 kB) -> app, once a day
Renfe real-time feeds -----------------------------------------------------> app, every 30 s
```

- The phone never handles the national feed (about 309 MB unzipped): a script reduces it to
  line C1, and the tests run before the new file is committed.
- A downloaded timetable replaces the current one only if it parses, covers today and reaches at
  least as far.
- A train the real-time feed does not mention is not shown as "on time", and delays older than
  three minutes are ignored.
- Notices show their date, because old ones stay in the feed.
- Times are computed in Europe/Madrid, including trips past midnight.

Kotlin, Jetpack Compose, AlarmManager, Gson, Python and GitHub Actions. No back end and no
database.

## Limits

- Only line C1 and these four stations, direct trains.
- One reminder at a time, and it does not follow delays. It has been tried on an emulator, not
  yet on a real phone.
- The screens have no automated tests; they were checked by hand.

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

The [plan](docs/PLAN.md) records the data checks and how each phase went.

## Data and licence

Timetable and real-time data: Renfe Data, CC BY 4.0. This project is not affiliated with or
endorsed by Renfe. The code is under the [MIT licence](LICENSE).
