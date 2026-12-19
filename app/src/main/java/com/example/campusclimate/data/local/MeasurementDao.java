
package com.example.campusclimate.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MeasurementDao {

    // Insert a measurement
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(MeasurementEntity measurement);

    // Insert multiple measurements
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<MeasurementEntity> measurements);

    // Get measurements for a specific day
    @Query("SELECT * FROM measurements " +
            "WHERE timestamp >= :startOfDay " +
            "AND timestamp < :endOfDay " +
            "ORDER BY timestamp ASC")
    List<MeasurementEntity> getMeasurementsByDay(
            long startOfDay, long endOfDay);

    // Get measurements from the last 7 days
    @Query("SELECT * FROM measurements " +
            "WHERE timestamp >= :sevenDaysAgo " +
            "ORDER BY timestamp ASC")
    List<MeasurementEntity> getLastSevenDays(long sevenDaysAgo);

    // Delete measurements older than 30 days
    @Query("DELETE FROM measurements WHERE timestamp < :cutoff")
    void deleteOlderThan(long cutoff);

    // Get all measurements
    @Query("SELECT * FROM measurements ORDER BY timestamp DESC")
    List<MeasurementEntity> getAllMeasurements();
}

