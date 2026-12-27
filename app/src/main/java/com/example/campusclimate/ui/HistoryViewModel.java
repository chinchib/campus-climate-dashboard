
package com.example.campusclimate.ui;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusclimate.data.local.MeasurementEntity;
import com.example.campusclimate.data.local.MeasurementLocalRepository;
import com.example.campusclimate.model.WeatherReading;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public class HistoryViewModel extends AndroidViewModel {

    private static final long WINDOW_MS = 60L * 60L * 1000L;

    private final MeasurementLocalRepository repository;

    private final MutableLiveData<List<WeatherReading>> window =
            new MutableLiveData<>(new ArrayList<>());

    private final MutableLiveData<LocalDate> selectedDate =
            new MutableLiveData<>(LocalDate.now());

    private final MutableLiveData<List<WeatherReading>> day =
            new MutableLiveData<>(new ArrayList<>());

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable refreshTask = new Runnable() {
        @Override
        public void run() {
            loadWindow();
            handler.postDelayed(this, 5000);
        }
    };

    public HistoryViewModel(@NonNull Application application) {
        super(application);

        repository = new MeasurementLocalRepository(application);

        loadWindow();
        loadDay(selectedDate.getValue());

        handler.postDelayed(refreshTask, 5000);
    }

    public LiveData<List<WeatherReading>> getWindow() {
        return window;
    }

    public LiveData<LocalDate> getSelectedDate() {
        return selectedDate;
    }

    public LiveData<List<WeatherReading>> getDay() {
        return day;
    }

    public void selectDate(LocalDate date) {
        selectedDate.setValue(date);
        loadDay(date);
    }

    // Load measurements from the last hour
    private void loadWindow() {
        LocalDate today = LocalDate.now();
        ZoneId zone = ZoneId.systemDefault();

        long start = today.atStartOfDay(zone)
                .toInstant().toEpochMilli();

        long end = today.plusDays(1).atStartOfDay(zone)
                .toInstant().toEpochMilli();

        repository.getMeasurementsByDay(start, end, entities -> {
            long now = System.currentTimeMillis();
            List<WeatherReading> result = new ArrayList<>();

            for (MeasurementEntity entity : entities) {
                if (entity.timestamp >= now - WINDOW_MS
                        && entity.timestamp <= now) {
                    result.add(toWeatherReading(entity));
                }
            }

            window.setValue(result);
        });
    }

    // Load measurements for the selected date
    private void loadDay(LocalDate date) {
        if (date == null) return;

        ZoneId zone = ZoneId.systemDefault();

        long start = date.atStartOfDay(zone)
                .toInstant().toEpochMilli();

        long end = date.plusDays(1).atStartOfDay(zone)
                .toInstant().toEpochMilli();

        repository.getMeasurementsByDay(start, end, entities -> {
            List<WeatherReading> result = new ArrayList<>();

            for (MeasurementEntity entity : entities) {
                result.add(toWeatherReading(entity));
            }

            day.setValue(result);
        });
    }

    // Convert Room entity to the existing WeatherReading model
    private WeatherReading toWeatherReading(MeasurementEntity entity) {
        return new WeatherReading(
                entity.timestamp / 1000L,
                entity.temperature,
                entity.humidity,
                entity.irradiance,
                entity.windSpeed,
                entity.windDir,
                entity.pressure
        );
    }

    @Override
    protected void onCleared() {
        handler.removeCallbacks(refreshTask);
        super.onCleared();
    }
}
