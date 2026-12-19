package com.example.campusclimate.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;

import com.example.campusclimate.data.FakeRepository;
import com.example.campusclimate.model.WeatherReading;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HistoryViewModel extends ViewModel {
    private static final long WINDOW_S = 3600; // 1 hour

    private final FakeRepository repository = new FakeRepository();
    private final List<WeatherReading> buffer = new ArrayList<>();
    private final MutableLiveData<List<WeatherReading>> window = new MutableLiveData<>();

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

    @Override
    protected void onCleared() {
        repository.getLatest().removeObserver(observer);
        repository.stop();
    }
}