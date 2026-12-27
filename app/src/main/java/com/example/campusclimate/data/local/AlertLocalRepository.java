
package com.example.campusclimate.data.local;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AlertLocalRepository {

    private final AlertDao alertDao;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    // Production constructor
    public AlertLocalRepository(Context context) {
        this(AppDatabase.getInstance(context));
    }

    // Constructor for database testing
    public AlertLocalRepository(AppDatabase database) {
        alertDao = database.alertDao();
    }

    public void saveAlert(AlertEntity alert) {

        if (alert == null) return;

        executor.execute(() -> alertDao.insert(alert));
    }

    public interface AlertCallback {
        void onResult(List<AlertEntity> alerts);
    }

    public void getAllAlerts(AlertCallback callback) {

        executor.execute(() -> {

            List<AlertEntity> result =
                    alertDao.getAllAlerts();

            mainHandler.post(() ->
                    callback.onResult(result));
        });
    }

    public void deleteOlderThan30Days() {

        executor.execute(() -> {

            long cutoff = System.currentTimeMillis()
                    - 30L * 24 * 60 * 60 * 1000;

            alertDao.deleteOlderThan(cutoff);
        });
    }
}
