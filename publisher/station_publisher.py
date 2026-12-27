"""Publish simulated station readings using wall-clock time."""

import argparse
import json
import logging
import math
import os
import random
import threading
import time
import uuid
from datetime import datetime
from zoneinfo import ZoneInfo


def clamp(value, low, high):
    return max(low, min(high, value))


def make_reading(local_time, rng, previous_direction):
    """Match the units and field names used by the Wokwi sketch."""
    hour = local_time.hour + local_time.minute / 60 + local_time.second / 3600
    solar = 1000 * math.sin(math.pi * (hour - 6) / 14) if 6 < hour < 20 else 0
    direction = (previous_direction + rng.gauss(0, 8)) % 360
    return {
        "temp": round(17 + 5 * math.sin(math.pi * (hour - 9) / 12) + rng.gauss(0, 0.3), 1),
        "hum": round(clamp(68 - 12 * math.sin(math.pi * (hour - 9) / 12) + rng.gauss(0, 1.5), 20, 100), 1),
        "irr": round(clamp(solar * (1 + rng.gauss(0, 0.03)), 0, 1200), 1),
        "windSpeed": round(max(0, 5 + rng.gauss(0, 1.2)), 1),
        "windDir": int(direction),
        "pressure": round(1015 + rng.gauss(0, 0.4), 1),
    }, direction


def positive_interval(value):
    seconds = float(value)
    if not math.isfinite(seconds) or seconds <= 0:
        raise argparse.ArgumentTypeError("interval must be a positive finite number")
    return seconds


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", default=os.getenv("MQTT_BROKER_HOST", "broker.hivemq.com"))
    parser.add_argument("--port", type=int, default=int(os.getenv("MQTT_BROKER_PORT", "1883")))
    parser.add_argument("--topic", default=os.getenv("MQTT_TOPIC", "ensat/FYO/station"))
    parser.add_argument("--interval", type=positive_interval, default=10.0, help="wall-clock seconds between readings")
    parser.add_argument("--dry-run", action="store_true", help="print one reading without connecting")
    args = parser.parse_args()
    if not 1 <= args.port <= 65535 or not args.host or not args.topic or "+" in args.topic or "#" in args.topic:
        parser.error("provide a host, a valid port, and a topic without wildcards")

    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    zone = ZoneInfo("Africa/Casablanca")
    rng = random.Random()
    direction = 270.0
    if args.dry_run:
        reading, _ = make_reading(datetime.now(zone), rng, direction)
        print(json.dumps(reading))
        return

    import paho.mqtt.client as mqtt

    connected = threading.Event()
    client = mqtt.Client(
        callback_api_version=mqtt.CallbackAPIVersion.VERSION2,
        client_id="campus-python-" + uuid.uuid4().hex[:8],
    )

    def on_connect(_client, _userdata, _flags, reason_code, _properties):
        if reason_code.is_failure:
            logging.warning("MQTT connection refused: %s", reason_code)
            connected.clear()
        else:
            logging.info("Connected to %s:%s", args.host, args.port)
            connected.set()

    def on_disconnect(_client, _userdata, _flags, reason_code, _properties):
        connected.clear()
        logging.warning("Disconnected: %s; waiting for reconnect", reason_code)

    client.on_connect = on_connect
    client.on_disconnect = on_disconnect
    client.reconnect_delay_set(min_delay=1, max_delay=30)
    client.connect_async(args.host, args.port, keepalive=30)
    client.loop_start()
    next_publish = time.monotonic()
    try:
        while True:
            if not connected.wait(timeout=1):
                continue
            now = time.monotonic()
            if now < next_publish:
                time.sleep(min(0.2, next_publish - now))
                continue
            reading, direction = make_reading(datetime.now(zone), rng, direction)
            payload = json.dumps(reading, separators=(",", ":"))
            result = client.publish(args.topic, payload, qos=0, retain=False)
            if result.rc == mqtt.MQTT_ERR_SUCCESS:
                logging.info("Queued on %s: %s", args.topic, payload)
            else:
                logging.warning("Publish failed: %s", mqtt.error_string(result.rc))
            # Skip missed intervals after a disconnect instead of sending a burst.
            next_publish = now + args.interval
    except KeyboardInterrupt:
        logging.info("Stopping publisher")
    finally:
        client.disconnect()
        client.loop_stop()


if __name__ == "__main__":
    main()
