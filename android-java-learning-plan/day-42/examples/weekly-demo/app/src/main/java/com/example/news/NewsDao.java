package com.example.news;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/**
 * Room DAO for news cache.
 */
@Dao
public interface NewsDao {

    @Query("SELECT * FROM news ORDER BY id ASC")
    List<NewsEntity> getAll();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<NewsEntity> newsList);

    @Query("DELETE FROM news")
    void deleteAll();
}
