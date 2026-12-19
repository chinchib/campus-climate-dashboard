
package com.example.campusclimate.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "measurements")
public class MeasurementEntity {

    @PrimaryKey
    public long timestamp;

    public double temperature;
    public double humidity;
    public double irradiance;
    public double windSpeed;
    public int windDir;
    public double pressure;
    public double uv;
    public String source;

    public MeasurementEntity() {
    }
}

