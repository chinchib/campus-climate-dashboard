
package com.example.campusclimate.data.local;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.campusclimate.model.WeatherReading;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MeasurementLocalRepositoryTest {

    private AppDatabase database;
    private MeasurementLocalRepository repository;
    private MeasurementDao dao;

    @Before
    public void setUp() {

        Context context =
                ApplicationProvider.getApplicationContext();

        database = Room.inMemoryDatabaseBuilder(
                        context,
                        AppDatabase.class
                )
                .allowMainThreadQueries()
                .build();

        dao = database.measurementDao();

        repository = new MeasurementLocalRepository(database);
    }

    @After
    public void tearDown() {

        if (database != null) {
            database.close();
        }
    }

    @Test
    public void weatherReadingIsSavedCorrectly() throws Exception {

        long timestampSeconds = 1700000000L;

        WeatherReading reading = new WeatherReading(
                timestampSeconds,
                25.0,
                60.0,
                700.0,
                5.0,
                270,
                1015.0
        );

        CountDownLatch latch = new CountDownLatch(1);

        repository.saveMeasurement(reading);

        // Wait until the repository executor finishes saving.
        new Thread(() -> {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            latch.countDown();
        }).start();

        assertTrue(latch.await(3, TimeUnit.SECONDS));

        List<MeasurementEntity> result =
                dao.getAllMeasurements();

        assertEquals(1, result.size());

        MeasurementEntity saved = result.get(0);

        assertEquals(
                timestampSeconds * 1000L,
                saved.timestamp
        );

        assertEquals(25.0, saved.temperature, 0.001);
        assertEquals(60.0, saved.humidity, 0.001);
        assertEquals(700.0, saved.irradiance, 0.001);
        assertEquals(5.0, saved.windSpeed, 0.001);
        assertEquals(270, saved.windDir);
        assertEquals(1015.0, saved.pressure, 0.001);
        assertEquals(0.0, saved.uv, 0.001);
        assertEquals("SIMULATED", saved.source);
    }
}
