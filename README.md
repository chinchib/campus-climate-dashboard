# Campus Climate Dashboard

An Android dashboard for a Tangier campus climate station. It receives station packets over MQTT, displays current readings, and stores history and threshold alerts locally.

## Components

- **Android app** in `app/` — subscribes to MQTT and displays readings.
- **Wokwi sketch** in `wokwi/sketch.ino` — simulates an ESP32 station.
- **Python publisher** in `publisher/` — an alternative station simulator that sends packets on a wall-clock schedule from your computer.

The station values are simulated. The Android app also polls Open-Meteo for current temperature, humidity, wind and pressure. When that data is fresh, it takes precedence over the corresponding simulated fields. Irradiance comes from the station packet.

## MQTT configuration

The default public broker is `broker.hivemq.com`, port `1883`, and the topic is `ensat/FYO/station`.

In Android **Settings**, enter `tcp://broker.hivemq.com:1883` for the broker URL. The sketch uses the hostname and port separately. All three components must use the same broker and topic.

Run **one publisher at a time** on the same topic. Stop the Wokwi simulation before starting Python, or configure a separate topic on both the publisher and Android app.

The public broker is shared and port 1883 is unencrypted. Use a unique topic and an authenticated, encrypted broker for a deployment. Never commit credentials.

## Run the Android app

1. Open the repository root in Android Studio and sync Gradle.
2. Install the requested Android SDK if prompted, then run on a device or emulator with internet access.
3. Start either publisher below. Look for `Subscribed to MQTT topic: ensat/FYO/station` and `Received:` under the `MqttService` Logcat tag.

Gradle defaults can be overridden locally with `broker.url` and `mqtt.topic` in `local.properties`. A saved broker setting in the app takes precedence over the Gradle default. Keep `local.properties` out of Git.

## Run the Python publisher

Install Python 3.10 or newer. From the repository root, on Windows PowerShell run

```powershell
py -3 -m venv publisher/.venv
.\publisher\.venv\Scripts\python.exe -m pip install -r publisher/requirements.txt
.\publisher\.venv\Scripts\python.exe publisher/station_publisher.py --dry-run
.\publisher\.venv\Scripts\python.exe publisher/station_publisher.py
```

On macOS or Linux, use

```bash
python3 -m venv publisher/.venv
publisher/.venv/bin/python -m pip install -r publisher/requirements.txt
publisher/.venv/bin/python publisher/station_publisher.py
```

Press Ctrl+C to stop. The publisher connects to MQTT and sends a simulated reading every 10 real-world seconds while connected. It reconnects after a connection loss and skips missed intervals. The solar profile uses the local time in Morocco. The console reports when a packet is queued for sending. QoS 0 does not guarantee delivery.

Use `--interval 5` to change the interval, or `--host`, `--port` and `--topic` to override the defaults. The `--dry-run` option prints one JSON sample without connecting. Run the tests without a broker using

```bash
python -m unittest discover -s publisher -p "test_*.py"
```

The computer must stay awake and the publisher process must remain running for continuous updates.

## Run Wokwi

Open the [CampusClimate Wokwi project](https://wokwi.com/projects/483931744247768065), or copy `wokwi/sketch.ino` into an ESP32 project with the PubSubClient library. Start the simulation and check the Serial Monitor for successful publishes.

The `delay(10)` call goes immediately inside `void loop()`, before the Wi-Fi check. Wokwi recommends a short delay to reduce simulator workload. The sketch still uses `PERIODE_MS = 10000` for its publish interval. Simulation time can advance slower than wall-clock time, and inactive browser tabs can pause the simulator. Keep the simulator visible for a demo. See the [Wokwi FAQ](https://docs.wokwi.com/faq).

## Reading format

The app expects JSON with these fields

```json
{"temp":21.4,"hum":63.0,"irr":812.5,"windSpeed":5.2,"windDir":270,"pressure":1015.3}
```

Units are °C, percent, W/m², m/s, degrees and hPa respectively. The dashboard's freshness indicator uses elapsed wall-clock time since the last valid station packet. If updates stop, it becomes stale and eventually offline.
