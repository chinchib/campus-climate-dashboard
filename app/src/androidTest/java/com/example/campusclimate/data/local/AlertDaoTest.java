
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
public class AlertDaoTest {

    private AppDatabase database;
    private AlertDao dao;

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

        dao = database.alertDao();
    }

    @After
    public void closeDatabase() {

        if (database != null) {
            database.close();
        }
    }

    private AlertEntity createAlert(
            long timestamp,
            String type,
            double value,
            double threshold) {

        AlertEntity alert = new AlertEntity();

        alert.timestamp = timestamp;
        alert.type = type;
        alert.value = value;
        alert.threshold = threshold;

        return alert;
    }

    @Test
    public void insertAndRetrieveAlert() {

        dao.insert(createAlert(
                1000L, "TEMPERATURE", 42.0, 40.0));

        List<AlertEntity> result = dao.getAllAlerts();

        assertEquals(1, result.size());
        assertEquals("TEMPERATURE", result.get(0).type);
        assertEquals(42.0, result.get(0).value, 0.001);
    }

    @Test
    public void retrieveAlertsInDescendingOrder() {

        dao.insert(createAlert(
                1000L, "TEMPERATURE", 42.0, 40.0));

        dao.insert(createAlert(
                3000L, "IRRADIANCE", 1200.0, 1100.0));

        dao.insert(createAlert(
                2000L, "TEMPERATURE", 41.0, 40.0));

        List<AlertEntity> result = dao.getAllAlerts();

        assertEquals(3, result.size());
        assertEquals(3000L, result.get(0).timestamp);
        assertEquals(2000L, result.get(1).timestamp);
        assertEquals(1000L, result.get(2).timestamp);
    }

    @Test
    public void getAlertsByPeriod() {

        dao.insert(createAlert(
                1000L, "TEMPERATURE", 42.0, 40.0));

        dao.insert(createAlert(
                2000L, "IRRADIANCE", 1200.0, 1100.0));

        dao.insert(createAlert(
                3000L, "TEMPERATURE", 41.0, 40.0));

        List<AlertEntity> result =
                dao.getAlertsByPeriod(1500L, 3500L);

        assertEquals(2, result.size());
        assertEquals(3000L, result.get(0).timestamp);
        assertEquals(2000L, result.get(1).timestamp);
    }

    @Test
    public void deleteOlderAlerts() {

        dao.insert(createAlert(
                1000L, "TEMPERATURE", 42.0, 40.0));

        dao.insert(createAlert(
                2000L, "IRRADIANCE", 1200.0, 1100.0));

        dao.insert(createAlert(
                3000L, "TEMPERATURE", 41.0, 40.0));

        dao.deleteOlderThan(2000L);

        List<AlertEntity> result = dao.getAllAlerts();

        assertEquals(2, result.size());
        assertEquals(3000L, result.get(0).timestamp);
        assertEquals(2000L, result.get(1).timestamp);
    }
}
