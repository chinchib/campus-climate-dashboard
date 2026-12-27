package com.example.campusclimate.data.remote;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

/** Open-Meteo is free with no key: this URL is not a secret. */
public interface OpenMeteoApi {

    String BASE_URL = "https://api.open-meteo.com/";
    double TANGER_LAT = 35.76;
    double TANGER_LON = -5.80;
    String CURRENT_FIELDS =
            "temperature_2m,relative_humidity_2m,wind_speed_10m,wind_direction_10m,surface_pressure";

    @GET("v1/forecast")
    Call<OpenMeteoResponse> current(@Query("latitude") double lat,
                                    @Query("longitude") double lon,
                                    @Query("current") String fields,
                                    @Query("wind_speed_unit") String windUnit);

    static OpenMeteoApi create() {
        OkHttpClient http = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build();
        return new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(http)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OpenMeteoApi.class);
    }
}