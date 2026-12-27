
package com.example.campusclimate.data;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class AlertConditionTrackerTest {

    private AlertConditionTracker tracker;

    @Before
    public void setUp() {
        tracker = new AlertConditionTracker();
    }

    @Test
    public void temperatureAboveThresholdTriggersAlert() {
        assertTrue(
                tracker.shouldTriggerTemperature(42.0, 40.0)
        );
    }

    @Test
    public void temperatureBelowThresholdDoesNotTriggerAlert() {
        assertFalse(
                tracker.shouldTriggerTemperature(35.0, 40.0)
        );
    }

    @Test
    public void temperatureAtThresholdDoesNotTriggerAlert() {
        assertFalse(
                tracker.shouldTriggerTemperature(40.0, 40.0)
        );
    }

    @Test
    public void temperatureDoesNotTriggerDuplicateAlerts() {
        assertTrue(
                tracker.shouldTriggerTemperature(42.0, 40.0)
        );

        assertFalse(
                tracker.shouldTriggerTemperature(43.0, 40.0)
        );
    }

    @Test
    public void temperatureCanTriggerAgainAfterReset() {
        assertTrue(
                tracker.shouldTriggerTemperature(42.0, 40.0)
        );

        assertFalse(
                tracker.shouldTriggerTemperature(35.0, 40.0)
        );

        assertTrue(
                tracker.shouldTriggerTemperature(41.0, 40.0)
        );
    }

    @Test
    public void irradianceAboveThresholdTriggersAlert() {
        assertTrue(
                tracker.shouldTriggerIrradiance(1200.0, 1100.0)
        );
    }

    @Test
    public void irradianceDoesNotTriggerDuplicateAlerts() {
        assertTrue(
                tracker.shouldTriggerIrradiance(1200.0, 1100.0)
        );

        assertFalse(
                tracker.shouldTriggerIrradiance(1150.0, 1100.0)
        );
    }

    @Test
    public void irradianceCanTriggerAgainAfterReset() {
        assertTrue(
                tracker.shouldTriggerIrradiance(1200.0, 1100.0)
        );

        assertFalse(
                tracker.shouldTriggerIrradiance(900.0, 1100.0)
        );

        assertTrue(
                tracker.shouldTriggerIrradiance(1150.0, 1100.0)
        );
    }

    @Test
    public void temperatureAndIrradianceAreIndependent() {

        assertTrue(
                tracker.shouldTriggerTemperature(42.0, 40.0)
        );

        assertTrue(
                tracker.shouldTriggerIrradiance(1200.0, 1100.0)
        );

        assertFalse(
                tracker.shouldTriggerTemperature(43.0, 40.0)
        );

        assertFalse(
                tracker.shouldTriggerIrradiance(1250.0, 1100.0)
        );
    }
}
