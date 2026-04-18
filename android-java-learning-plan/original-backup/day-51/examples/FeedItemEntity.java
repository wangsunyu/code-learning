package com.example.day51;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity representing a feed item cached locally.
 */
@Entity(tableName = "feed_item")
public class FeedItemEntity {

    @PrimaryKey
    @NonNull
    public String itemId;

    public String title;

    public String coverUrl;

    public String category;

    public long publishedAt;

    public boolean isFavorite;
}
