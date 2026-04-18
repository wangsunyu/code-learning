package com.example.day21;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "article")
public class ArticleEntity {
    @PrimaryKey
    public String id;
    public String title;
    public String summary;
    public String imageUrl;
    public String content;
    public long timestamp;
}
