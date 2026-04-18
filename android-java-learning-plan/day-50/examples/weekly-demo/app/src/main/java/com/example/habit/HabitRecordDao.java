package com.example.habit;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HabitRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(HabitRecord record);

    @Query("SELECT * FROM habit_records WHERE habitId = :habitId AND date = :date LIMIT 1")
    HabitRecord getRecordForDate(int habitId, long date);

    @Query("SELECT * FROM habit_records WHERE habitId = :habitId AND date >= :start AND date <= :end ORDER BY date ASC")
    LiveData<List<HabitRecord>> getRecordsForRange(int habitId, long start, long end);

    @Query("SELECT * FROM habit_records WHERE date >= :start AND date <= :end")
    LiveData<List<HabitRecord>> getAllRecordsForRange(long start, long end);

    @Query("SELECT COUNT(*) FROM habit_records WHERE habitId = :habitId AND completed = 1")
    int getCompletedCount(int habitId);

    @Query("DELETE FROM habit_records")
    void deleteAll();
}
