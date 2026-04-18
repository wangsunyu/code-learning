package com.example.news;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room Entity for offline cache.
 */
@Entity(tableName = "news")
public class NewsEntity {
    @PrimaryKey
    private int id;
    private String title;
    private String summary;
    private String content;
    private String imageUrl;
    private String source;
    private String publishTime;

    public NewsEntity() {
    }

    public NewsEntity(int id, String title, String summary, String content, String imageUrl, String source, String publishTime) {
        this.id = id;
        this.title = title;
        this.summary = summary;
        this.content = content;
        this.imageUrl = imageUrl;
        this.source = source;
        this.publishTime = publishTime;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(String publishTime) {
        this.publishTime = publishTime;
    }

    /**
     * Convert entity to plain model.
     */
    public News toNews() {
        return new News(id, title, summary, content, imageUrl, source, publishTime);
    }

    /**
     * Create entity from plain model.
     */
    public static NewsEntity fromNews(News news) {
        return new NewsEntity(
                news.getId(),
                news.getTitle(),
                news.getSummary(),
                news.getContent(),
                news.getImageUrl(),
                news.getSource(),
                news.getPublishTime()
        );
    }
}
