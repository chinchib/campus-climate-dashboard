package com.example.campusclimate.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.campusclimate.model.AlertEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AlertLogViewModel extends ViewModel {
    private final MutableLiveData<List<AlertEntry>> alerts = new MutableLiveData<>();

    public AlertLogViewModel() {
        alerts.setValue(fakeAlerts());
    }

    public LiveData<List<AlertEntry>> getAlerts() {
        return alerts;
    }

    /** TEMPORARY: 12 fake alerts over the last 7 days, newest first. */
    private List<AlertEntry> fakeAlerts() {
        Random random = new Random(42);
        long now = System.currentTimeMillis() / 1000;
        List<AlertEntry> list = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            long ts = now - (long) (random.nextDouble() * 7 * 24 * 3600);
            if (random.nextBoolean()) {
                list.add(new AlertEntry(ts, AlertEntry.Type.TEMPERATURE,
                        40.1 + random.nextDouble() * 4, 40));
            } else {
                list.add(new AlertEntry(ts, AlertEntry.Type.IRRADIANCE,
                        1100 + random.nextDouble() * 80, 1100));
            }
        }
        list.sort((a, b) -> Long.compare(b.getTs(), a.getTs()));
        return list;
    }
}