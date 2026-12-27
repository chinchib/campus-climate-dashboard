
package com.example.campusclimate.data;

import android.content.Context;

import com.example.campusclimate.data.local.AlertEntity;
import com.example.campusclimate.data.local.AlertLocalRepository;
import com.example.campusclimate.model.AlertEntry;
import com.example.campusclimate.model.WeatherReading;

public class AlertManager {

    private final SettingsStore settings;
    private final AlertLocalRepository alertRepository;
    private final NotificationHelper notificationHelper;

    private final AlertConditionTracker conditionTracker =
            new AlertConditionTracker();

    public AlertManager(Context context) {

        settings = new SettingsStore(context);
        alertRepository = new AlertLocalRepository(context);
        notificationHelper = new NotificationHelper(context);

        alertRepository.deleteOlderThan30Days();
    }

    public void checkReading(WeatherReading reading) {

        if (reading == null) return;

        float tempThreshold = settings.getTempThreshold();
        float irrThreshold = settings.getIrrThreshold();

        // Temperature alert
        if (conditionTracker.shouldTriggerTemperature(
                reading.getTemp(), tempThreshold)) {

            saveAlert(
                    AlertEntry.Type.TEMPERATURE,
                    reading.getTemp(),
                    tempThreshold,
                    reading.getTs()
            );
        }

        // Irradiance alert
        if (conditionTracker.shouldTriggerIrradiance(
                reading.getIrr(), irrThreshold)) {

            saveAlert(
                    AlertEntry.Type.IRRADIANCE,
                    reading.getIrr(),
                    irrThreshold,
                    reading.getTs()
            );
        }
    }

    private void saveAlert(
            AlertEntry.Type type,
            double value,
            double threshold,
            long timestampSeconds) {

        AlertEntity alert = new AlertEntity();

        alert.timestamp = timestampSeconds * 1000L;
        alert.type = type.name();
        alert.value = value;
        alert.threshold = threshold;

        alertRepository.saveAlert(alert);

        notificationHelper.showAlert(
                type, value, threshold);
    }
}
