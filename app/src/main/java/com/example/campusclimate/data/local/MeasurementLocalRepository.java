
package com.example.campusclimate.data.local;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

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

    // Production constructor
    public MeasurementLocalRepository(Context context) {
        this(AppDatabase.getInstance(context));
    }

    // Constructor used for database testing
    public MeasurementLocalRepository(AppDatabase database) {
        measurementDao = database.measurementDao();
        deleteOlderThan30Days();
    }

    public void saveMeasurement(WeatherReading reading) {

        if (reading == null) return;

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

            entity.uv = 0.0;
            entity.source = "SIMULATED";

            measurementDao.insert(entity);
        });
    }

    public interface MeasurementCallback {
        void onResult(List<MeasurementEntity> measurements);
    }

    public void getMeasurementsByDay(
            long startOfDay,
            long endOfDay,
            MeasurementCallback callback) {

        executor.execute(() -> {

            List<MeasurementEntity> result =
                    measurementDao.getMeasurementsByDay(
                            startOfDay, endOfDay);

            mainHandler.post(() -> callback.onResult(result));
        });
    }

    public void getLastSevenDays(MeasurementCallback callback) {

        executor.execute(() -> {

            long sevenDaysAgo = System.currentTimeMillis()
                    - 7L * 24 * 60 * 60 * 1000;

            List<MeasurementEntity> result =
                    measurementDao.getLastSevenDays(sevenDaysAgo);

            mainHandler.post(() -> callback.onResult(result));
        });
    }

    public void deleteOlderThan30Days() {

        executor.execute(() -> {

            long thirtyDaysAgo = System.currentTimeMillis()
                    - 30L * 24 * 60 * 60 * 1000;

            measurementDao.deleteOlderThan(thirtyDaysAgo);
        });
    }

    public void getAllMeasurements(MeasurementCallback callback) {

        executor.execute(() -> {

            List<MeasurementEntity> result =
                    measurementDao.getAllMeasurements();

            mainHandler.post(() -> callback.onResult(result));
        });
    }
}
