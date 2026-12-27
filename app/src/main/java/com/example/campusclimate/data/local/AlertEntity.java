
package com.example.campusclimate.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "alerts")
public class AlertEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public long timestamp;

    public String type;

    public double value;

    public double threshold;

    public AlertEntity() {
    }
}
