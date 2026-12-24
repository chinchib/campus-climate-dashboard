package com.example.campusclimate;

import android.app.Application;

import com.example.campusclimate.data.SettingsStore;

public class CampusApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        SettingsStore.applyTheme(new SettingsStore(this).getTheme());
    }
}