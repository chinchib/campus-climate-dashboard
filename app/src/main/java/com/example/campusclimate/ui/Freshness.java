package com.example.campusclimate.ui;

public enum Freshness {
    FRESH, STALE, OFFLINE;

    public static final long FRESH_MAX_S = 30;   // green under 30 s
    public static final long STALE_MAX_S = 120;  // orange up to 2 min, then red

    public static Freshness fromAgeSeconds(long ageSeconds) {
        if (ageSeconds < FRESH_MAX_S) return FRESH;
        if (ageSeconds <= STALE_MAX_S) return STALE;
        return OFFLINE;
    }
}