
package com.example.campusclimate.util;

import com.example.campusclimate.data.local.MeasurementEntity;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class EnergyCalculatorTest {

    @Test
    public void testDailyEnergyCalculation() {

        MeasurementEntity m1 = new MeasurementEntity();
        m1.timestamp = 1000000;
        m1.irradiance = 400;

        MeasurementEntity m2 = new MeasurementEntity();
        m2.timestamp = 4600000;
        m2.irradiance = 600;

        MeasurementEntity m3 = new MeasurementEntity();
        m3.timestamp = 8200000;
        m3.irradiance = 800;

        double result = EnergyCalculator.calculateDailyEnergy(
                Arrays.asList(m1, m2, m3)
        );

        assertEquals(1.2, result, 0.0001);
    }

    @Test
    public void testEmptyMeasurements() {

        double result = EnergyCalculator.calculateDailyEnergy(
                Collections.emptyList()
        );

        assertEquals(0.0, result, 0.0001);
    }

    @Test
    public void testSingleMeasurement() {

        MeasurementEntity m1 = new MeasurementEntity();
        m1.timestamp = 1000000;
        m1.irradiance = 500;

        double result = EnergyCalculator.calculateDailyEnergy(
                Collections.singletonList(m1)
        );

        assertEquals(0.0, result, 0.0001);
    }
}
