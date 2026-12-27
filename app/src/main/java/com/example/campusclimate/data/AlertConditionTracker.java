
package com.example.campusclimate.data;

public class AlertConditionTracker {

    private boolean temperatureAlertActive = false;
    private boolean irradianceAlertActive = false;

    public boolean shouldTriggerTemperature(
            double value, double threshold) {

        if (value > threshold) {

            if (!temperatureAlertActive) {
                temperatureAlertActive = true;
                return true;
            }

        } else {
            temperatureAlertActive = false;
        }

        return false;
    }

    public boolean shouldTriggerIrradiance(
            double value, double threshold) {

        if (value > threshold) {

            if (!irradianceAlertActive) {
                irradianceAlertActive = true;
                return true;
            }

        } else {
            irradianceAlertActive = false;
        }

        return false;
    }
}
