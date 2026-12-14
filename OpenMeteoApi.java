package com.example.campusclimate;

import com.google.gson.annotations.SerializedName;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;


public interface OpenMeteoApi {

    @GET("v1/forecast")
    Call<OpenMeteoResponse> getCurrentWeather(
            @Query("latitude") double latitude,
            @Query("longitude") double longitude,
            @Query("current") String currentFields,
            @Query("timezone") String timezone
    );

    /** Fields requested in the "current" parameter. */
    String CURRENT_FIELDS =
            "temperature_2m,relative_humidity_2m,wind_speed_10m,"
                    + "wind_direction_10m,surface_pressure,uv_index";

    double TANGER_LAT = 35.76;
    double TANGER_LON = -5.80;

    /** JSON response returned by Open-Meteo (deserialized with Gson). */
    class OpenMeteoResponse {
        @SerializedName("current")
        public Current current;
    }

    class Current {
        @SerializedName("time")
        public String time;

        @SerializedName("temperature_2m")
        public Double temperature;      // °C

        @SerializedName("relative_humidity_2m")
        public Double humidity;         // %

        @SerializedName("wind_speed_10m")
        public Double windSpeed;        // km/h by default (add wind_speed_unit=ms for m/s)

        @SerializedName("wind_direction_10m")
        public Double windDirection;    // degrees

        @SerializedName("surface_pressure")
        public Double pressure;         // hPa

        @SerializedName("uv_index")
        public Double uvIndex;
    }
}