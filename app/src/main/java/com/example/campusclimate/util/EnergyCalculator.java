
package com.example.campusclimate.util;

import com.example.campusclimate.data.local.MeasurementEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class EnergyCalculator {

    /**
     * Calculates daily solar energy using
     * the trapezoidal integration method.
     *
     * @param measurements measurements from one day
     * @return energy in kWh/m²
     */
    public static double calculateDailyEnergy(
            List<MeasurementEntity> measurements) {

        if (measurements == null || measurements.size() < 2) {
            return 0.0;
        }

        // Copy and sort measurements by timestamp
        List<MeasurementEntity> sorted =
                new ArrayList<>(measurements);

        Collections.sort(sorted,
                Comparator.comparingLong(m -> m.timestamp));

        double totalEnergy = 0.0;

        for (int i = 0; i < sorted.size() - 1; i++) {

            MeasurementEntity current = sorted.get(i);
            MeasurementEntity next = sorted.get(i + 1);

            // Time difference in milliseconds
            long deltaTime = next.timestamp - current.timestamp;

            // Ignore duplicate or invalid intervals
            if (deltaTime <= 0) {
                continue;
            }

            double g1 = current.irradiance;
            double g2 = next.irradiance;

            // Ignore invalid irradiance values
            if (!Double.isFinite(g1) || !Double.isFinite(g2)
                    || g1 < 0 || g2 < 0) {
                continue;
            }

            // Trapezoidal integration
            double averageIrradiance = (g1 + g2) / 2.0;

            double deltaHours = deltaTime / 3600000.0;

            totalEnergy += averageIrradiance * deltaHours / 1000.0;
        }

        return totalEnergy;
    }
}
