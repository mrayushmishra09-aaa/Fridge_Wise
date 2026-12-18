package com.example.fridgewise.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.example.fridgewise.model.ActivityRecord;
import java.util.List;

@Dao
public interface ActivityDao {
    @Insert
    void insert(ActivityRecord record);

    @Query("SELECT * FROM activity_records ORDER BY timestamp DESC LIMIT :limit")
    List<ActivityRecord> getRecentActivities(int limit);

    @Query("SELECT * FROM activity_records ORDER BY timestamp DESC")
    List<ActivityRecord> getAllActivities();

    @Query("DELETE FROM activity_records")
    void clearAll();
}
