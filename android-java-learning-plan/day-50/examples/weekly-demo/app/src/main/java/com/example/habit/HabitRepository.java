package com.example.habit;

import android.app.Application;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HabitRepository {
    private static HabitRepository instance;
    private final HabitDao habitDao;
    private final HabitRecordDao recordDao;
    private final ExecutorService executor;

    private HabitRepository(Application application) {
        AppDatabase db = AppDatabase.getInstance(application);
        habitDao = db.habitDao();
        recordDao = db.habitRecordDao();
        executor = Executors.newSingleThreadExecutor();
    }

    public static synchronized HabitRepository getInstance(Application application) {
        if (instance == null) {
            instance = new HabitRepository(application);
        }
        return instance;
    }

    public LiveData<List<Habit>> getAllHabits() {
        return habitDao.getAllHabits();
    }

    public void insertHabit(Habit habit, Callback<Long> callback) {
        executor.execute(() -> {
            long id = habitDao.insert(habit);
            if (callback != null) {
                callback.onComplete(id);
            }
        });
    }

    public void updateHabit(Habit habit) {
        executor.execute(() -> habitDao.update(habit));
    }

    public void deleteHabit(Habit habit) {
        executor.execute(() -> habitDao.delete(habit));
    }

    public void deleteAllHabits() {
        executor.execute(() -> habitDao.deleteAll());
    }

    public void insertRecord(HabitRecord record) {
        executor.execute(() -> recordDao.insert(record));
    }

    public void getRecordForDate(int habitId, long date, Callback<HabitRecord> callback) {
        executor.execute(() -> {
            HabitRecord r = recordDao.getRecordForDate(habitId, date);
            if (callback != null) callback.onComplete(r);
        });
    }

    public LiveData<List<HabitRecord>> getRecordsForRange(int habitId, long start, long end) {
        return recordDao.getRecordsForRange(habitId, start, end);
    }

    public LiveData<List<HabitRecord>> getAllRecordsForRange(long start, long end) {
        return recordDao.getAllRecordsForRange(start, end);
    }

    public void getCompletedCount(int habitId, Callback<Integer> callback) {
        executor.execute(() -> {
            int count = recordDao.getCompletedCount(habitId);
            if (callback != null) callback.onComplete(count);
        });
    }

    public void deleteAllRecords() {
        executor.execute(() -> recordDao.deleteAll());
    }

    public interface Callback<T> {
        void onComplete(T result);
    }
}
