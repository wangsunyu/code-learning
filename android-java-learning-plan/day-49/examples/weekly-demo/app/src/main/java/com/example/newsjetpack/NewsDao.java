package com.example.newsjetpack;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface NewsDao {

    @Query("SELECT * FROM news ORDER BY id ASC")
    LiveData<List<NewsEntity>> getAllNews();

    @Query("SELECT * FROM news WHERE isFavorite = 1 ORDER BY id ASC")
    LiveData<List<NewsEntity>> getFavoriteNews();

    @Query("SELECT * FROM news WHERE id = :id LIMIT 1")
    LiveData<NewsEntity> getNewsById(int id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<NewsEntity> news);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(NewsEntity news);

    @Update
    void update(NewsEntity news);

    @Query("UPDATE news SET isFavorite = :favorite WHERE id = :id")
    void setFavorite(int id, boolean favorite);

    @Query("DELETE FROM news WHERE isFavorite = 0")
    void deleteNonFavorites();
}
