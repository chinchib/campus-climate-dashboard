package com.example.campusclimate.ui;

import java.util.Locale;

public final class UnitFormat {
    private UnitFormat() {}

    public static String temp(double celsius, boolean fahrenheit, Locale l) {
        return fahrenheit
                ? String.format(l, "%.1f °F", celsius * 9.0 / 5.0 + 32)
                : String.format(l, "%.1f °C", celsius);
    }

    public static String speed(double metersPerSecond, boolean kmh, Locale l) {
        return kmh
                ? String.format(l, "%.1f km/h", metersPerSecond * 3.6)
                : String.format(l, "%.1f m/s", metersPerSecond);
    }
}