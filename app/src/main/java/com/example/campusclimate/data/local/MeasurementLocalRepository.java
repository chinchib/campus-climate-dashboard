
package com.example.campusclimate.data.local;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.room.Room;

import com.example.campusclimate.model.WeatherReading;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MeasurementLocalRepository {

    private final MeasurementDao measurementDao;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    // Constructor
    public MeasurementLocalRepository(Context context) {

        AppDatabase database =
                AppDatabase.getInstance(context);

        measurementDao = database.measurementDao();

        // Delete old measurements at startup
        deleteOlderThan30Days();
    }

    // Save one weather measurement
    public void saveMeasurement(WeatherReading reading) {

        executor.execute(() -> {

            MeasurementEntity entity = new MeasurementEntity();

            // Convert seconds to milliseconds
            entity.timestamp = reading.getTs() * 1000L;

            entity.temperature = reading.getTemp();
            entity.humidity = reading.getHum();
            entity.irradiance = reading.getIrr();
            entity.windSpeed = reading.getWindSpeed();
            entity.windDir = reading.getWindDir();
            entity.pressure = reading.getPressure();

            // Temporary values until the shared model
            // includes UV and source fields
            entity.uv = 0.0;
            entity.source = "SIMULATED";

            measurementDao.insert(entity);
        });
    }

    // Callback for returning database results
    public interface MeasurementCallback {
        void onResult(List<MeasurementEntity> measurements);
    }

    // Retrieve measurements for one day
    // startOfDay and endOfDay must be in milliseconds
    public void getMeasurementsByDay(
            long startOfDay,
            long endOfDay,
            MeasurementCallback callback) {

        executor.execute(() -> {

            List<MeasurementEntity> result =
                    measurementDao.getMeasurementsByDay(
                            startOfDay, endOfDay);

            mainHandler.post(() ->
                    callback.onResult(result));
        });
    }

    // Retrieve measurements from the last 7 days
    public void getLastSevenDays(
            MeasurementCallback callback) {

        executor.execute(() -> {

            long sevenDaysAgo =
                    System.currentTimeMillis()
                            - 7L * 24 * 60 * 60 * 1000;

            List<MeasurementEntity> result =
                    measurementDao.getLastSevenDays(sevenDaysAgo);

            mainHandler.post(() ->
                    callback.onResult(result));
        });
    }

    // Delete measurements older than 30 days
    public void deleteOlderThan30Days() {

        executor.execute(() -> {

            long thirtyDaysAgo =
                    System.currentTimeMillis()
                            - 30L * 24 * 60 * 60 * 1000;

            measurementDao.deleteOlderThan(thirtyDaysAgo);
        });
    }
}
