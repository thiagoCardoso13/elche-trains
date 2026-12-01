# Elche–Alicante trains: plan

An Android app showing the next Cercanías trains between Elche and Alicante (line C-1).

## Goal

Show Android skills (Kotlin, Jetpack Compose) on real open data. Everything must be free and
must not require a payment card.

## Scope

- Next departures between two chosen stations, usable offline.
- Favourite routes.
- A reminder when it is time to leave.
- Delays and service alerts when a real-time feed is available.
- Out of scope: tickets, accounts, a back end of our own, iOS.

## Design

- Kotlin, Jetpack Compose, AlarmManager for reminders, Gson to read the real-time JSON. No database: the filtered
  timetable is a small text file (about 93 kB) read into memory.
- Timetable from Renfe's Cercanías GTFS, filtered to line C-1 by a scheduled GitHub Actions job.
- Real time from Renfe's GTFS-Realtime feeds.
- Dates and times in Europe/Madrid, including trips past midnight and the GTFS calendar.
- Unit tests, UI tests, GitHub Actions building the APK.

## Data check (2026-11-30)

Static timetable: <https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip>,
listed in the `horarios-cercanias` dataset on data.renfe.com, CC BY 4.0 (attribution required).

- National feed: about 16 MB zipped and 309 MB unzipped (`stop_times.txt` alone is 283 MB).
- Line C1 serves Elche/Elx-Parc (62103), Elche/Elx-Carrús (62102), Torrellano (62104) and
  Alicante/Alacant-Terminal (60911).
- 38 trips call at Elche on Tuesday 2026-12-01 and 25 on Sunday 2026-12-06, both directions.
- `calendar.txt` only covers 2026-11-30 to 2026-12-29; there is no `calendar_dates.txt`.

Consequences: the phone must not process the national feed. A scheduled GitHub Actions job
filters it to C1 and publishes a small file, which the app downloads and keeps for offline use.
The app says when its timetable has expired. Each date has its own service id, so holidays are already reflected in the calendar.

Real time, checked once on 2026-11-30 at 19:07 (JSON, GTFS-Realtime 2.0, no key needed):

- <https://gtfsrt.renfe.com/trip_updates.json> (about 190 kB): 464 of 465 trip ids matched the
  static timetable; 5 were on the Alicante C1 routes (41T0001C1, 41T0002C1). Seen fields: trip
  delay in seconds and one `stopTimeUpdate` each in the samples inspected.
- <https://gtfsrt.renfe.com/alerts.json> (about 70 kB): 2 alerts for those routes, free text in
  Spanish describing delayed trains.

So phase 4 is feasible. A trip missing from the feed must not be shown as "on time".

## Distribution

APK in GitHub Releases, with a demo video. No Play Store (it charges a registration fee).
The README must say the app is not affiliated with Renfe.

## Phases

0. Check the data; empty app that builds, one test, CI. Done on 2026-11-30: builds, test
   and lint pass, runs on an emulator; CI green. Compose BOM is held at
   2026.09.00 because newer versions need compileSdk 37.1.
1. Import the timetable and query next departures, with tests. Done on 2026-12-01:
   `tools/filter_gtfs.py`, a weekly workflow that commits the new file, and the file bundled in
   the app. Downloading updates from inside the app needs a public URL, so it is left for phase 5,
   when the repository becomes public. Until then the app only has the bundled timetable.
2. Screens: station choice, departures, favourites. Done on 2026-12-01: one scrolling screen,
   favourites and last route kept on the phone, light and dark. Checked by hand on an emulator;
   there are no automated UI tests yet.
3. Reminders. Done on 2026-12-01: one reminder at a time, with AlarmManager, set again after a
   restart. Exact only if the user allows it; otherwise the app says it may be late. Checked on
   an emulator with its clock moved forward, not yet on a real phone.
4. Delays and alerts. Done on 2026-12-01: asked every 30 s while the screen is visible, delays
   older than 3 minutes are ignored, late trains stay listed, alerts show their date. The parser
   was run against the 2026-11-30 19:07 capture; delays have not yet been seen live in the app,
   because there were no trains running at the time. The reminder does not follow delays.
5. Release: signed APK, an app icon of its own, timetable download inside the app. Icon,
   download and signing script done on 2026-12-01, with R8 shrinking (about 1.1 MB). The download
   was tested against a local server; the real address only works once the repository is public.
   The release build was checked on an emulator signed with the debug key. Delays were also seen
   live in the app that morning. Signed with the release key on
   2026-12-01. The repository was made public and 1.0.0 published in GitHub
   Releases the same day; the download from the real address succeeded on an emulator.
6. Present: README, demo video, portfolio, LinkedIn. Done on 2026-12-01: README with a demo GIF, portfolio page, LinkedIn entry and a
   scheduled post.
