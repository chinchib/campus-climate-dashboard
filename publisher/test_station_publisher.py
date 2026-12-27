import random
import unittest
from datetime import datetime

from station_publisher import make_reading


class ReadingTests(unittest.TestCase):
    def test_payload_and_ranges(self):
        rng = random.Random(42)
        direction = 270.0
        for hour in range(24):
            reading, direction = make_reading(datetime(2026, 1, 1, hour), rng, direction)
            self.assertEqual(set(reading), {"temp", "hum", "irr", "windSpeed", "windDir", "pressure"})
            self.assertTrue(0 <= reading["irr"] <= 1200)
            self.assertTrue(20 <= reading["hum"] <= 100)
            self.assertTrue(0 <= reading["windDir"] < 360)
            self.assertGreaterEqual(reading["windSpeed"], 0)
            if hour <= 6 or hour >= 20:
                self.assertEqual(reading["irr"], 0)

    def test_solar_peak(self):
        reading, _ = make_reading(datetime(2026, 1, 1, 13), random.Random(1), 270)
        self.assertGreater(reading["irr"], 800)


if __name__ == "__main__":
    unittest.main()
