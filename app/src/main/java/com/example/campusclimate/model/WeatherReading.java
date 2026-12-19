package com.example.campusclimate.model;

public class WeatherReading {
    private final long ts;
    private final double temp;
    private final double hum;
    private final double irr;
    private final double windSpeed;
    private final int windDir;
    private final double pressure;

    public WeatherReading(long ts, double temp, double hum, double irr,
                          double windSpeed, int windDir, double pressure) {
        this.ts = ts;
        this.temp = temp;
        this.hum = hum;
        this.irr = irr;
        this.windSpeed = windSpeed;
        this.windDir = windDir;
        this.pressure = pressure;
    }

    public long getTs() { return ts; }
    public double getTemp() { return temp; }
    public double getHum() { return hum; }
    public double getIrr() { return irr; }
    public double getWindSpeed() { return windSpeed; }
    public int getWindDir() { return windDir; }
    public double getPressure() { return pressure; }
}