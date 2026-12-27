
package com.example.campusclimate.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusclimate.data.local.AlertEntity;
import com.example.campusclimate.data.local.AlertLocalRepository;
import com.example.campusclimate.model.AlertEntry;

import java.util.ArrayList;
import java.util.List;

public class AlertLogViewModel extends AndroidViewModel {

    private final MutableLiveData<List<AlertEntry>> alerts =
            new MutableLiveData<>(new ArrayList<>());

    private final AlertLocalRepository repository;

    public AlertLogViewModel(@NonNull Application application) {
        super(application);

        repository = new AlertLocalRepository(application);

        loadAlerts();
    }

    public LiveData<List<AlertEntry>> getAlerts() {
        return alerts;
    }

    public void loadAlerts() {

        repository.getAllAlerts(entities -> {

            List<AlertEntry> result = new ArrayList<>();

            for (AlertEntity entity : entities) {

                AlertEntry.Type type;

                try {
                    type = AlertEntry.Type.valueOf(entity.type);
                } catch (IllegalArgumentException | NullPointerException e) {
                    continue;
                }

                result.add(new AlertEntry(
                        entity.timestamp / 1000L,
                        type,
                        entity.value,
                        entity.threshold
                ));
            }

            alerts.postValue(result);
        });
    }
}
