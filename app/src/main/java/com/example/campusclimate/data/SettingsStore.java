package com.example.campusclimate.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class SettingsStore {
    public static final String THEME_SYSTEM = "SYSTEM";
    public static final String THEME_LIGHT = "LIGHT";
    public static final String THEME_DARK = "DARK";

    private static final String KEY_BROKER_URL = "broker_url";
    private static final String KEY_TEMP_THRESHOLD = "temp_threshold"; // always in °C
    private static final String KEY_IRR_THRESHOLD = "irr_threshold";   // W/m²
    private static final String KEY_FAHRENHEIT = "unit_fahrenheit";
    private static final String KEY_KMH = "unit_kmh";
    private static final String KEY_THEME = "theme";

    private final SharedPreferences prefs;

    public SettingsStore(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public String getBrokerUrl() { return prefs.getString(KEY_BROKER_URL, ""); }
    public void setBrokerUrl(String v) { prefs.edit().putString(KEY_BROKER_URL, v).apply(); }

    public float getTempThreshold() { return prefs.getFloat(KEY_TEMP_THRESHOLD, 40f); }
    public void setTempThreshold(float v) { prefs.edit().putFloat(KEY_TEMP_THRESHOLD, v).apply(); }

    public float getIrrThreshold() { return prefs.getFloat(KEY_IRR_THRESHOLD, 1100f); }
    public void setIrrThreshold(float v) { prefs.edit().putFloat(KEY_IRR_THRESHOLD, v).apply(); }

    public boolean isFahrenheit() { return prefs.getBoolean(KEY_FAHRENHEIT, false); }
    public void setFahrenheit(boolean v) { prefs.edit().putBoolean(KEY_FAHRENHEIT, v).apply(); }

    public boolean isKmh() { return prefs.getBoolean(KEY_KMH, false); }
    public void setKmh(boolean v) { prefs.edit().putBoolean(KEY_KMH, v).apply(); }

    public String getTheme() { return prefs.getString(KEY_THEME, THEME_SYSTEM); }
    public void setTheme(String v) { prefs.edit().putString(KEY_THEME, v).apply(); }

    public static void applyTheme(String theme) {
        switch (theme) {
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }
}