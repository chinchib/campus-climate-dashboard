package com.example.campusclimate.model;

public class AlertEntry {
    public enum Type { TEMPERATURE, IRRADIANCE }

    private final long ts;          // Unix seconds
    private final Type type;
    private final double value;     // measured value that triggered the alert
    private final double threshold; // threshold at that moment

    public AlertEntry(long ts, Type type, double value, double threshold) {
        this.ts = ts;
        this.type = type;
        this.value = value;
        this.threshold = threshold;
    }

    public long getTs() { return ts; }
    public Type getType() { return type; }
    public double getValue() { return value; }
    public double getThreshold() { return threshold; }
}