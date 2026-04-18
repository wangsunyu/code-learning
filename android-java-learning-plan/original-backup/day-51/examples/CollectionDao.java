package com.example.day51;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.core.db.entity.FeedItemEntity;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;

/**
 * FeedItem 与搜索历史的数据访问对象。
 */
@Dao
public interface CollectionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Completable insertOrUpdateFeedItem(FeedItemEntity item);

    @Query("DELETE FROM feed_item WHERE itemId = :itemId")
    Completable deleteById(String itemId);

    @Query("SELECT * FROM feed_item WHERE category = :category ORDER BY publishedAt DESC")
    Single<List<FeedItemEntity>> getByCategory(String category);

    @Query("SELECT * FROM feed_item ORDER BY publishedAt DESC LIMIT :limit OFFSET :offset")
    Single<List<FeedItemEntity>> getFeedItems(int limit, int offset);

    @Query("SELECT * FROM feed_item WHERE isFavorite = 1 ORDER BY publishedAt DESC")
    Single<List<FeedItemEntity>> getFavorites();

    @Query("DELETE FROM search_history WHERE timestamp < :expireTime")
    Completable deleteExpiredHistory(long expireTime);
}
