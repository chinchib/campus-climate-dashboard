package com.example.campusclimate.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import com.example.campusclimate.data.FakeRepository;
import com.example.campusclimate.model.WeatherReading;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HistoryViewModel extends ViewModel {
    private static final long WINDOW_S = 3600; // 1 hour

    private final FakeRepository repository = new FakeRepository();
    private final List<WeatherReading> buffer = new ArrayList<>();
    private final MutableLiveData<List<WeatherReading>> window = new MutableLiveData<>();

    // --- daily curve ---
    private final MutableLiveData<LocalDate> selectedDate = new MutableLiveData<>(LocalDate.now());
    private final LiveData<List<WeatherReading>> day =
            Transformations.map(selectedDate, this::fakeDay);

    private final Observer<WeatherReading> observer = r -> {
        if (r == null) return;
        buffer.add(r);
        // drop everything older than 1 hour
        while (!buffer.isEmpty() && buffer.get(0).getTs() < r.getTs() - WINDOW_S) {
            buffer.remove(0);
        }
        window.setValue(new ArrayList<>(buffer));
    };

    public HistoryViewModel() {
        seedFakeHistory();
        window.setValue(new ArrayList<>(buffer));
        repository.getLatest().observeForever(observer);
        repository.start();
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
    }

    /** TEMPORARY: one fake point per minute for the past hour, so the chart isn't empty. */
    private void seedFakeHistory() {
        long now = System.currentTimeMillis() / 1000;
        Random random = new Random();
        for (int i = 59; i >= 1; i--) {
            buffer.add(new WeatherReading(
                    now - i * 60L,
                    22 + 3 * Math.sin(i / 10.0) + random.nextGaussian() * 0.3,
                    60,
                    Math.max(0, 600 + 300 * Math.sin(i / 15.0) + random.nextGaussian() * 15),
                    5, 270, 1015));
        }
    }

    /**
     * TEMPORARY: fake irradiance for one day, 1 point every 10 min between 6h and 20h.
     * To replace later with the Room query for that day (Person 2).
     */
    private List<WeatherReading> fakeDay(LocalDate date) {
        List<WeatherReading> list = new ArrayList<>();
        long startS = date.atStartOfDay(ZoneId.systemDefault()).toEpochSecond();
        long nowS = System.currentTimeMillis() / 1000;
        Random random = new Random(date.toEpochDay());
        double dayFactor = 0.55 + random.nextDouble() * 0.45; // sunny vs cloudy day
        double cloud = 1.0;
        for (int minute = 6 * 60; minute <= 20 * 60; minute += 10) {
            long ts = startS + minute * 60L;
            if (ts > nowS) break; // no data in the future (today is partial)
            double hour = minute / 60.0;
            double clear = 1000 * Math.sin(Math.PI * (hour - 6) / 14.0);
            cloud = Math.max(0.3, Math.min(1.0, cloud + random.nextGaussian() * 0.08));
            double irr = Math.max(0, clear * dayFactor * cloud + random.nextGaussian() * 8);
            list.add(new WeatherReading(ts, 20, 60, irr, 5, 270, 1015));
        }
        return list;
    }

    @Override
    protected void onCleared() {
        repository.getLatest().removeObserver(observer);
        repository.stop();
    }
}