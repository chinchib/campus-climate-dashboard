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

    // current state of the random walk (starts close to the seeded history)
    private double temp = 22.3;
    private double hum = 60;
    private double irr = 620;
    private double wind = 5;
    private int windDir = 270;
    private double pressure = 1015;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            latest.setValue(nextReading());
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

    private WeatherReading nextReading() {
        temp = clamp(temp + random.nextGaussian() * 0.1, 10, 42);
        hum = clamp(hum + random.nextGaussian() * 0.5, 20, 95);
        irr = clamp(irr + random.nextGaussian() * 15, 0, 1200);
        wind = clamp(wind + random.nextGaussian() * 0.3, 0, 20);
        windDir = (windDir + (int) Math.round(random.nextGaussian() * 8) + 360) % 360;
        pressure = clamp(pressure + random.nextGaussian() * 0.1, 995, 1035);
        return new WeatherReading(System.currentTimeMillis() / 1000,
                temp, hum, irr, wind, windDir, pressure);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}