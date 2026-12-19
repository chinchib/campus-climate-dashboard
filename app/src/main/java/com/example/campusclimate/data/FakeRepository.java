package com.example.campusclimate.data;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusclimate.model.WeatherReading;

import java.util.Random;

public class FakeRepository {
    private static final long PERIOD_MS = 3000;

    private final MutableLiveData<WeatherReading> latest = new MutableLiveData<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            latest.setValue(randomReading());
            handler.postDelayed(this, PERIOD_MS);
        }
    };

    public LiveData<WeatherReading> getLatest() {
        return latest;
    }

    public void start() {
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    public void stop() {
        handler.removeCallbacks(tick);
    }

    private WeatherReading randomReading() {
        return new WeatherReading(
                System.currentTimeMillis() / 1000L,
                15 + random.nextDouble() * 25,     // 15-40 °C
                30 + random.nextDouble() * 60,     // 30-90 %
                random.nextDouble() * 1200,        // 0-1200 W/m²
                random.nextDouble() * 15,          // 0-15 m/s
                random.nextInt(360),               // 0-359 °
                1000 + random.nextDouble() * 30);  // 1000-1030 hPa
    }
}