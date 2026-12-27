
package com.example.campusclimate.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.Observer;
import com.example.campusclimate.data.AlertManager;
import com.example.campusclimate.data.FakeRepository;
import com.example.campusclimate.data.local.MeasurementLocalRepository;
import com.example.campusclimate.model.WeatherReading;

public class DashboardViewModel extends AndroidViewModel {
    private final AlertManager alertManager;
    private final FakeRepository repository;
    private final MeasurementLocalRepository localRepository;
    private final Observer<WeatherReading> storageObserver;

    private boolean running = true;

    public DashboardViewModel(@NonNull Application application) {
        super(application);

        repository = new FakeRepository();
        localRepository = new MeasurementLocalRepository(application);
        alertManager = new AlertManager(application);

        storageObserver = reading -> {
            if (reading != null) {
                localRepository.saveMeasurement(reading);
                alertManager.checkReading(reading);
            }
        };
        repository.getLatest().observeForever(storageObserver);

        repository.start();
    }

    public androidx.lifecycle.LiveData<WeatherReading> getLatest() {
        return repository.getLatest();
    }

    public void toggleSimulation() {
        if (running) {
            repository.stop();
        } else {
            repository.start();
        }

        running = !running;
    }

    @Override
    protected void onCleared() {
        repository.getLatest().removeObserver(storageObserver);
        repository.stop();
        super.onCleared();
    }
}
