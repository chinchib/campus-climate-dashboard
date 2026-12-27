package com.example.campusclimate;

import android.app.Application;

import com.example.campusclimate.data.SettingsStore;
import com.example.campusclimate.data.ReadingStore;
import com.example.campusclimate.data.WeatherRepository;

public class CampusApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ReadingStore store = ReadingStore.get(this);
        WeatherRepository.get().addListener(store::record);
        SettingsStore.applyTheme(new SettingsStore(this).getTheme());
    }
}