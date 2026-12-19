package com.example.campusclimate.ui;

public enum Freshness {
    FRESH, STALE, OFFLINE;

    // TEST values (5 s / 15 s). Real values from the CDC: 30 and 120.
    public static final long FRESH_MAX_S = 30;
    public static final long STALE_MAX_S = 120;

    public static Freshness fromAgeSeconds(long ageSeconds) {
        if (ageSeconds < FRESH_MAX_S) return FRESH;
        if (ageSeconds <= STALE_MAX_S) return STALE;
        return OFFLINE;
    }
}