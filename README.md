# 🌦️ Campus Climate Dashboard

A real-time climate monitoring dashboard for Tangier, Morocco.

Built with Android Studio, MQTT, Wokwi and Python, the project combines weather data from Open-Meteo with a simulated IoT weather station.

## ✨ Features

- ☀️ Live solar irradiance gauge
- 🌡️ Temperature and humidity monitoring
- 💨 Wind speed and direction
- 📊 Historical climate charts
- 🔔 Threshold-based alerts
- 🟢 Live, stale and offline connection indicators
- 📱 Android dashboard with customizable units and themes
- 🛰️ MQTT integration with an ESP32 simulation
- 🐍 Python publisher for continuous development
- 💾 Local SQLite storage

## 🏗️ System Architecture

```text
  Wokwi ESP32 ──┐
                ├── MQTT ──► HiveMQ ──► Android Dashboard
  Python ───────┘                            ▲
                                             │ HTTPS
                                        Open-Meteo
```

### How it works

| Component | Role |
|---|---|
| 🔌 **Wokwi ESP32** | Simulates an IoT weather station |
| 🐍 **Python** | Generates continuous simulated readings |
| ☁️ **HiveMQ** | Routes MQTT messages to the Android app |
| 🌍 **Open-Meteo** | Provides current weather estimates |
| 📱 **Android** | Displays readings and stores history |

> **Note**  
> Wokwi and Python are alternative publishers. Run one at a time on the same MQTT topic.

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Java | Android application |
| Android Studio | Mobile development |
| Gradle | Build system |
| MQTT | IoT messaging |
| HiveMQ | Public MQTT broker |
| ESP32 | Simulated IoT station |
| Wokwi | Embedded systems simulation |
| Python | Wall-clock station publisher |
| Open-Meteo | Current weather estimates |
| SQLite | Local reading history |

## 📡 How Data Flows

### Station data

The station generates simulated readings and publishes them through MQTT.

```text
Python / Wokwi → HiveMQ → Android App
```

The default publishing interval is 10 seconds. Wokwi uses simulation time, while Python uses elapsed real-world time.

### Weather data

The Android app independently requests current weather information for Tangier from Open-Meteo every 10 minutes.

```text
Open-Meteo → Android App
```

### Data sources

| Measurement | Source |
|---|---|
| Solar irradiance | Simulated station |
| Temperature | Open-Meteo |
| Humidity | Open-Meteo |
| Wind speed | Open-Meteo |
| Wind direction | Open-Meteo |
| Pressure | Open-Meteo |

When Open-Meteo data is unavailable or stale, the app can use the corresponding station values.

## ☀️ Solar Irradiance Model

The simulated station uses a sinusoidal daily profile.

- Sunrise is modeled at 06:00.
- Peak irradiance occurs at 13:00.
- Sunset is modeled at 20:00.
- Small random variations simulate changes in sunlight.
- Irradiance is zero outside the modeled daylight period.

The model is designed for demonstrations and testing. It does not represent measured solar radiation or account for seasonal changes in daylight.

## 📂 Project Structure

```text
campus-climate-dashboard/
├── app/
│   └── src/main/
│       ├── java/
│       └── res/
├── gradle/
├── publisher/
│   ├── station_publisher.py
│   ├── requirements.txt
│   ├── test_station_publisher.py
│   └── .gitignore
├── wokwi/
│   └── sketch.ino
├── build.gradle
├── settings.gradle
└── README.md
```

## 🚀 Getting Started

### Option 1 — Android Dashboard

1. Clone this repository.
2. Open the project in Android Studio.
3. Sync Gradle and install any requested Android SDK components.
4. Run the app on an emulator or Android device.
5. Start either the Python publisher or Wokwi simulation.

### Option 2 — Python Publisher

Requirements

- Python 3.10+
- Internet connection

From the repository root, open PowerShell and run

```powershell
py -3 -m venv publisher/.venv

.\publisher\.venv\Scripts\python.exe -m pip install -r publisher/requirements.txt

.\publisher\.venv\Scripts\python.exe publisher/station_publisher.py
```

The publisher generates simulated station readings every 10 seconds.

To stop it, press `Ctrl+C`.

For macOS or Linux

```bash
python3 -m venv publisher/.venv

publisher/.venv/bin/python -m pip install -r publisher/requirements.txt

publisher/.venv/bin/python publisher/station_publisher.py
```

### Option 3 — Wokwi ESP32

1. Open the [CampusClimate Wokwi project](https://wokwi.com/projects/483931744247768065).
2. Use the sketch from `wokwi/sketch.ino`.
3. Start the simulation.
4. Check the Serial Monitor for successful MQTT publishes.

Keep the simulation visible during demonstrations. Browser background throttling can slow or pause simulation time.

## 🔌 MQTT Configuration

| Setting | Value |
|---|---|
| Broker | `broker.hivemq.com` |
| Port | `1883` |
| Topic | `ensat/FYO/station` |
| Android broker URL | `tcp://broker.hivemq.com:1883` |
| Default interval | 10 seconds |

The broker and topic must match across the publisher and Android app.

The public HiveMQ broker is shared and the default connection is unencrypted. Use an authenticated, encrypted broker and a unique topic for production deployments.

## 📨 Example MQTT Payload

```json
{
  "temp": 21.4,
  "hum": 63.0,
  "irr": 812.5,
  "windSpeed": 5.2,
  "windDir": 270,
  "pressure": 1015.3
}
```

| Field | Unit |
|---|---|
| `temp` | °C |
| `hum` | % |
| `irr` | W/m² |
| `windSpeed` | m/s |
| `windDir` | Degrees |
| `pressure` | hPa |

## 🟢 Dashboard Status

| Status | Meaning |
|---|---|
| 🟢 En direct | Recent station data |
| 🟠 Données anciennes | No recent station update |
| 🔴 Hors ligne | Station data is no longer fresh |

The status is based on the time since the last valid MQTT reading.

## 🧪 Testing

Run Python tests from the repository root

```bash
python -m unittest discover -s publisher -p "test_*.py"
```

Run Android unit tests on Windows

```powershell
.\gradlew.bat testDebugUnitTest
```

Preview a simulated reading without connecting to MQTT

```powershell
.\publisher\.venv\Scripts\python.exe publisher/station_publisher.py --dry-run
```

## 🔧 Troubleshooting

### The dashboard stays offline

- Check that a publisher is running.
- Verify the broker URL includes `tcp://` and port `1883`.
- Check that the MQTT topic matches exactly.
- Filter Android Studio Logcat by `MqttService`.
- Check your network connection.

### Wokwi publishes slowly

Simulation time may advance slower than real time. Keep the Wokwi tab visible or use the Python publisher for continuous testing.

### Some values rarely change

Open-Meteo is polled every 10 minutes. Solar irradiance updates with incoming station packets.

## 🔮 Future Improvements

- [ ] Connect physical ESP32 weather sensors
- [ ] Add seasonal solar calculations
- [ ] Incorporate cloud cover into the solar model
- [ ] Deploy a secured MQTT broker
- [ ] Expand historical analytics

## 🎯 Project Goal

Campus Climate Dashboard explores how mobile applications, IoT messaging and weather APIs can work together to visualize environmental data in real time.