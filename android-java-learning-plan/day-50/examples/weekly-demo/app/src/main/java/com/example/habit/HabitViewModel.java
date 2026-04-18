package com.example.habit;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.Calendar;
import java.util.List;

public class HabitViewModel extends AndroidViewModel {
    private final HabitRepository repository;
    private final LiveData<List<Habit>> allHabits;
    private final MutableLiveData<Long> weekStartLiveData = new MutableLiveData<>();
    private final LiveData<List<HabitRecord>> weeklyRecords;

    public HabitViewModel(@NonNull Application application) {
        super(application);
        repository = HabitRepository.getInstance(application);
        allHabits = repository.getAllHabits();
        weekStartLiveData.setValue(getWeekStartTimestamp());
        weeklyRecords = Transformations.switchMap(weekStartLiveData, start -> {
            long end = start + 6L * 24 * 60 * 60 * 1000;
            return repository.getAllRecordsForRange(start, end);
        });
    }

    public LiveData<List<Habit>> getAllHabits() {
        return allHabits;
    }

    public void insertHabit(Habit habit) {
        repository.insertHabit(habit, null);
    }

    public void updateHabit(Habit habit) {
        repository.updateHabit(habit);
    }

    public void deleteHabit(Habit habit) {
        repository.deleteHabit(habit);
    }

    public void toggleHabitCompletion(int habitId, long date) {
        repository.getRecordForDate(habitId, date, record -> {
            if (record == null) {
                repository.insertRecord(new HabitRecord(habitId, date, true));
            } else {
                record.setCompleted(!record.isCompleted());
                repository.insertRecord(record);
            }
        });
    }

    public LiveData<List<HabitRecord>> getWeeklyRecords() {
        return weeklyRecords;
    }

    public LiveData<List<HabitRecord>> getRecordsForHabitRange(int habitId, long start, long end) {
        return repository.getRecordsForRange(habitId, start, end);
    }

    public void clearAllData() {
        repository.deleteAllRecords();
        repository.deleteAllHabits();
    }

    public static long getTodayTimestamp() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long getWeekStartTimestamp() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int offset = dayOfWeek - Calendar.MONDAY;
        if (offset < 0) offset += 7;
        cal.add(Calendar.DAY_OF_MONTH, -offset);
        return cal.getTimeInMillis();
    }
}
