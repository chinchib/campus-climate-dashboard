
package com.example.campusclimate.data.local;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MeasurementDaoTest {

    private AppDatabase database;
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
    }

    @After
    public void closeDatabase() {
        if (database != null) {
            database.close();
        }
    }

    private MeasurementEntity createMeasurement(
            long timestamp, double temperature) {

        MeasurementEntity measurement =
                new MeasurementEntity();

        measurement.timestamp = timestamp;
        measurement.temperature = temperature;
        measurement.humidity = 60.0;
        measurement.irradiance = 700.0;
        measurement.windSpeed = 5.0;
        measurement.windDir = 270;
        measurement.pressure = 1015.0;
        measurement.uv = 0.0;
        measurement.source = "TEST";

        return measurement;
    }

    @Test
    public void insertAndRetrieveMeasurement() {

        dao.insert(createMeasurement(1000000L, 25.0));

        List<MeasurementEntity> result =
                dao.getAllMeasurements();

        assertEquals(1, result.size());
        assertEquals(25.0, result.get(0).temperature, 0.001);
    }

    @Test
    public void insertMultipleMeasurements() {

        dao.insert(createMeasurement(1000000L, 20.0));
        dao.insert(createMeasurement(2000000L, 25.0));

        List<MeasurementEntity> result =
                dao.getAllMeasurements();

        assertEquals(2, result.size());
    }

    @Test
    public void getMeasurementsByDay() {

        dao.insert(createMeasurement(1500L, 20.0));
        dao.insert(createMeasurement(2500L, 25.0));
        dao.insert(createMeasurement(3500L, 30.0));

        List<MeasurementEntity> result =
                dao.getMeasurementsByDay(2000L, 3000L);

        assertEquals(1, result.size());
        assertEquals(25.0, result.get(0).temperature, 0.001);
    }

    @Test
    public void deleteOlderMeasurements() {

        dao.insert(createMeasurement(1000L, 20.0));
        dao.insert(createMeasurement(2000L, 25.0));
        dao.insert(createMeasurement(3000L, 30.0));

        dao.deleteOlderThan(2000L);

        List<MeasurementEntity> result =
                dao.getAllMeasurements();

        assertEquals(2, result.size());
    }

    @Test
    public void replaceMeasurementWithSameTimestamp() {

        dao.insert(createMeasurement(1000L, 20.0));
        dao.insert(createMeasurement(1000L, 30.0));

        List<MeasurementEntity> result =
                dao.getAllMeasurements();

        assertEquals(1, result.size());
        assertEquals(30.0, result.get(0).temperature, 0.001);
    }
}
