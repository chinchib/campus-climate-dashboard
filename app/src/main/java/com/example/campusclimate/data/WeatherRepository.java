package com.example.campusclimate.data;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusclimate.data.remote.OpenMeteoResponse;
import com.example.campusclimate.data.remote.StationPacket;
import com.example.campusclimate.model.WeatherReading;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single source of live data for the whole app.
 * Merge rule:
 *  - irradiance always comes from Wokwi (MQTT);
 *  - temp, hum, wind, pressure come from Open-Meteo if its answer is less than
 *    30 min old, otherwise from Wokwi as a fallback;
 *  - ts = reception time on the phone, set ONLY when an MQTT packet arrives,
 *    so the freshness dot goes red when Wokwi stops.
 */
public final class WeatherRepository {

    private static final String TAG = "WeatherRepository";
    private static final long METEO_MAX_AGE_S = 30 * 60;

    /** Person 2 plugs in here (Room insert + alerts). Called on a background thread. */
    public interface ReadingListener {
        void onNewReading(WeatherReading reading);
    }

    private static volatile WeatherRepository instance;

    public static WeatherRepository get() {
        if (instance == null) {
            synchronized (WeatherRepository.class) {
                if (instance == null) instance = new WeatherRepository();
            }
        }
        return instance;
    }

    private final MutableLiveData<WeatherReading> latest = new MutableLiveData<>();
    private final MutableLiveData<Boolean> brokerConnected = new MutableLiveData<>(false);
    private final List<ReadingListener> listeners = new CopyOnWriteArrayList<>();
    private final ExecutorService listenerThread = Executors.newSingleThreadExecutor();

    private OpenMeteoResponse.Current meteo;
    private long meteoTs;

    private WeatherRepository() {}

    // ----- read side (ViewModels) -----

    public LiveData<WeatherReading> getLatest() { return latest; }

    public LiveData<Boolean> isBrokerConnected() { return brokerConnected; }

    public void addListener(ReadingListener l) { if (l != null) listeners.add(l); }

    public void removeListener(ReadingListener l) { listeners.remove(l); }

    // ----- write side (MqttService only) -----

    public void setBrokerConnected(boolean connected) {
        brokerConnected.postValue(connected);   // background thread -> postValue
    }

    public synchronized void onOpenMeteo(OpenMeteoResponse.Current current) {
        if (current == null) return;
        meteo = current;
        meteoTs = nowSeconds();
    }

    public void onStationPacket(StationPacket p) {
        if (p == null || p.irr == null) return;   // bad packet: publish nothing

        WeatherReading reading;
        synchronized (this) {
            long now = nowSeconds();
            boolean meteoFresh = meteo != null && now - meteoTs <= METEO_MAX_AGE_S;
            OpenMeteoResponse.Current m = meteoFresh ? meteo : null;

            Double temp = pick(m == null ? null : m.temp, p.temp);
            Double hum = pick(m == null ? null : m.hum, p.hum);
            Double windSpeed = pick(m == null ? null : m.windSpeed, p.windSpeed);
            Double windDir = pick(m == null ? null : m.windDir, p.windDir);
            Double pressure = pick(m == null ? null : m.pressure, p.pressure);

            if (temp == null || hum == null || windSpeed == null
                    || windDir == null || pressure == null) {
                Log.w(TAG, "Incomplete reading, skipped");
                return;
            }

            int dir = (int) Math.round(windDir) % 360;
            reading = new WeatherReading(now, temp, hum, p.irr, windSpeed, dir, pressure);
        }

        latest.postValue(reading);

        final WeatherReading r = reading;
        listenerThread.execute(() -> {
            for (ReadingListener l : listeners) {
                try {
                    l.onNewReading(r);
                } catch (RuntimeException e) {
                    Log.e(TAG, "Listener failed", e);
                }
            }
        });
    }

    private static Double pick(Double preferred, Double fallback) {
        if (preferred != null && !preferred.isNaN() && !preferred.isInfinite()) return preferred;
        return fallback;
    }

    private static long nowSeconds() {
        return System.currentTimeMillis() / 1000L;
    }
}