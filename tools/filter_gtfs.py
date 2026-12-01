"""Reduce Renfe's national Cercanías GTFS feed to the C1 trips the app needs.

Usage: python3 tools/filter_gtfs.py feed.zip app/src/main/assets/timetable.txt

Output, one record per line (times are seconds from the start of the GTFS service day):
    V,first_date,last_date
    S,service_id,weekdays_from_monday,start_date,end_date
    T,trip_id,service_id,stop_id:arrival:departure;...
"""

import csv
import io
import sys
import zipfile
from collections import defaultdict

LINE = "C1"
STOPS = {"62102", "62103", "62104", "60911"}
WEEKDAYS = ("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")


def rows(feed, name):
    """Rows of one feed file as dicts. Renfe pads headers and values with spaces."""
    with feed.open(name) as raw:
        reader = csv.reader(io.TextIOWrapper(raw, "utf-8-sig"))
        header = [column.strip() for column in next(reader)]
        for values in reader:
            yield dict(zip(header, (value.strip() for value in values)))


def seconds(time):
    hours, minutes, secs = time.split(":")
    return int(hours) * 3600 + int(minutes) * 60 + int(secs)


def build(feed):
    routes = {r["route_id"] for r in rows(feed, "routes.txt") if r["route_short_name"] == LINE}
    services_by_trip = {
        t["trip_id"]: t["service_id"] for t in rows(feed, "trips.txt") if t["route_id"] in routes
    }

    calls = defaultdict(list)
    for row in rows(feed, "stop_times.txt"):
        if row["trip_id"] in services_by_trip and row["stop_id"] in STOPS:
            calls[row["trip_id"]].append(
                (int(row["stop_sequence"]), row["stop_id"],
                 seconds(row["arrival_time"]), seconds(row["departure_time"]))
            )
    # Other C1 lines in Spain share the name; only trips between two of our stations matter.
    calls = {trip: sorted(stops) for trip, stops in calls.items() if len(stops) > 1}
    if not calls:
        raise ValueError("no trips found: have the stop ids or the line name changed?")

    used = {services_by_trip[trip] for trip in calls}
    calendar = {c["service_id"]: c for c in rows(feed, "calendar.txt") if c["service_id"] in used}
    missing = used - calendar.keys()
    if missing:
        raise ValueError(f"services without calendar: {sorted(missing)}")

    first = min(c["start_date"] for c in calendar.values())
    last = max(c["end_date"] for c in calendar.values())
    lines = [f"V,{first},{last}"]
    for service, c in sorted(calendar.items()):
        mask = "".join(c[day] for day in WEEKDAYS)
        lines.append(f"S,{service},{mask},{c['start_date']},{c['end_date']}")
    for trip, stops in sorted(calls.items()):
        path = ";".join(f"{stop}:{arrival}:{departure}" for _, stop, arrival, departure in stops)
        lines.append(f"T,{trip},{services_by_trip[trip]},{path}")
    return "\n".join(lines) + "\n"


def main(source, target):
    with zipfile.ZipFile(source) as feed:
        text = build(feed)
    with open(target, "w", encoding="utf-8", newline="\n") as out:
        out.write(text)
    print(f"{target}: {text.count(chr(10) + 'T,')} trips")


if __name__ == "__main__":
    main(*sys.argv[1:])
