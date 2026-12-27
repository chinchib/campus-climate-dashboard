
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AlertLocalRepositoryTest {

    private AppDatabase database;
    private AlertLocalRepository repository;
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

        repository = new AlertLocalRepository(database);
    }

    @After
    public void tearDown() {

        if (database != null) {
            database.close();
        }
    }

    private AlertEntity createAlert() {

        AlertEntity alert = new AlertEntity();

        alert.timestamp = System.currentTimeMillis();
        alert.type = "TEMPERATURE";
        alert.value = 42.0;
        alert.threshold = 40.0;

        return alert;
    }

    @Test
    public void saveAlertStoresItInDatabase() throws Exception {

        repository.saveAlert(createAlert());

        // Wait until the asynchronous insertion completes.
        long deadline = System.currentTimeMillis() + 3000;

        List<AlertEntity> result = dao.getAllAlerts();

        while (result.isEmpty()
                && System.currentTimeMillis() < deadline) {

            Thread.sleep(50);
            result = dao.getAllAlerts();
        }

        assertEquals(1, result.size());
        assertEquals("TEMPERATURE", result.get(0).type);
        assertEquals(42.0, result.get(0).value, 0.001);
    }

    @Test
    public void getAllAlertsReturnsStoredAlerts() throws Exception {

        AlertEntity alert = createAlert();
        dao.insert(alert);

        CountDownLatch latch = new CountDownLatch(1);

        AtomicReference<List<AlertEntity>> result =
                new AtomicReference<>();

        repository.getAllAlerts(alerts -> {
            result.set(alerts);
            latch.countDown();
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));

        assertNotNull(result.get());
        assertEquals(1, result.get().size());
        assertEquals("TEMPERATURE", result.get().get(0).type);
    }
}
