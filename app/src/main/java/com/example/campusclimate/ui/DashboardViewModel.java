package com.example.campusclimate.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.campusclimate.data.FakeRepository;
import com.example.campusclimate.model.WeatherReading;

public class DashboardViewModel extends ViewModel {
    private final FakeRepository repository = new FakeRepository();

    public DashboardViewModel() {
        repository.start();
    }

    public LiveData<WeatherReading> getLatest() {
        return repository.getLatest();
    }
    private boolean running = true;

    public void toggleSimulation() {
        if (running) repository.stop(); else repository.start();
        running = !running;
    }

    @Override
    protected void onCleared() {
        repository.stop();
    }
}