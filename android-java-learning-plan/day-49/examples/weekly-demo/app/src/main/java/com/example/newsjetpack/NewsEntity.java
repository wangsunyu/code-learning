package com.example.newsjetpack;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "news")
public class NewsEntity {
    @PrimaryKey
    private int id;
    private String title;
    private String summary;
    private String content;
    private String imageUrl;
    private String category;
    private String author;
    private String publishDate;
    private boolean isFavorite;
    private long cachedAt;

    public NewsEntity() {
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getPublishDate() {
        return publishDate;
    }

    public void setPublishDate(String publishDate) {
        this.publishDate = publishDate;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public long getCachedAt() {
        return cachedAt;
    }

    public void setCachedAt(long cachedAt) {
        this.cachedAt = cachedAt;
    }

    public static NewsEntity fromNews(News news) {
        NewsEntity entity = new NewsEntity();
        entity.setId(news.getId());
        entity.setTitle(news.getTitle());
        entity.setSummary(news.getSummary());
        entity.setContent(news.getContent());
        entity.setImageUrl(news.getImageUrl());
        entity.setCategory(news.getCategory());
        entity.setAuthor(news.getAuthor());
        entity.setPublishDate(news.getPublishDate());
        entity.setFavorite(news.isFavorite());
        entity.setCachedAt(System.currentTimeMillis());
        return entity;
    }

    public News toNews() {
        return new News(id, title, summary, content, imageUrl, category, author, publishDate, isFavorite);
    }
}
