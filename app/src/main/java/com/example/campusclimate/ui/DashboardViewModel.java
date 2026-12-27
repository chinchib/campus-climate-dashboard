package com.example.campusclimate.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.campusclimate.data.WeatherRepository;
import com.example.campusclimate.model.WeatherReading;

/**
 * Exposes the live reading to the dashboard.
 * The data now comes from WeatherRepository, fed by MqttService (real MQTT + Open-Meteo).
 * The ViewModel does not start or stop MQTT: the service owns that.
 */
public class DashboardViewModel extends ViewModel {

    private final LiveData<WeatherReading> latest = WeatherRepository.get().getLatest();

    public LiveData<WeatherReading> getLatest() {
        return latest;
    }
}