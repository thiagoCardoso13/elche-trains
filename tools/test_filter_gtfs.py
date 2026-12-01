import io
import unittest
import zipfile

from filter_gtfs import build

CALENDAR_HEADER = (
    "service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date"
)


def feed(stop_times, calendar="S1,0,1,0,0,0,0,0,20261201,20261201"):
    files = {
        "routes.txt": "route_id ,route_short_name\nR1,C1\nR3,C3",
        "trips.txt": "route_id,service_id,trip_id\nR1,S1,A\nR3,S1,B",
        "stop_times.txt": "trip_id,arrival_time,departure_time,stop_id,stop_sequence\n" + stop_times,
        "calendar.txt": f"{CALENDAR_HEADER}\n{calendar}",
    }
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as archive:
        for name, text in files.items():
            archive.writestr(name, text)
    return zipfile.ZipFile(buffer)


class FilterTest(unittest.TestCase):
    def test_keeps_c1_trips_in_stop_order_with_times_past_midnight(self):
        text = build(feed(
            "A,24:10:00,24:11:00,60911 ,2\n"
            "A,23:50:00,23:50:00,62103,1\n"
            "A,23:55:00,23:55:00,99999,3\n"
            "B,08:00:00,08:00:00,62103,1\n"
            "B,08:30:00,08:30:00,60911,2"
        ))
        self.assertEqual(
            "V,20261201,20261201\n"
            "S,S1,0100000,20261201,20261201\n"
            "T,A,S1,62103:85800:85800;60911:87000:87060\n",
            text,
        )

    def test_fails_when_nothing_matches(self):
        with self.assertRaises(ValueError):
            build(feed("A,08:00:00,08:00:00,62103,1"))

    def test_fails_when_a_service_has_no_calendar(self):
        with self.assertRaises(ValueError):
            build(feed(
                "A,08:00:00,08:00:00,62103,1\nA,08:30:00,08:30:00,60911,2",
                calendar="OTHER,1,1,1,1,1,1,1,20261201,20261201",
            ))


if __name__ == "__main__":
    unittest.main()
