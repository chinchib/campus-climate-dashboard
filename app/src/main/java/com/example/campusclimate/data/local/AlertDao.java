
package com.example.campusclimate.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface AlertDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(AlertEntity alert);

    @Query("SELECT * FROM alerts ORDER BY timestamp DESC")
    List<AlertEntity> getAllAlerts();

    @Query("DELETE FROM alerts WHERE timestamp < :cutoff")
    void deleteOlderThan(long cutoff);

    @Query("SELECT * FROM alerts WHERE timestamp >= :start AND timestamp < :end ORDER BY timestamp DESC")
    List<AlertEntity> getAlertsByPeriod(long start, long end);
}

