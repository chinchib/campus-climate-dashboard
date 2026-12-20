package com.example.campusclimate.data.remote;

import com.google.gson.annotations.SerializedName;

/** Only the part of the Open-Meteo answer we use. */
public class OpenMeteoResponse {

    @SerializedName("current")
    public Current current;

    public static class Current {
        @SerializedName("temperature_2m")       public Double temp;
        @SerializedName("relative_humidity_2m") public Double hum;
        @SerializedName("wind_speed_10m")       public Double windSpeed;
        @SerializedName("wind_direction_10m")   public Double windDir;
        @SerializedName("surface_pressure")     public Double pressure;
    }
}