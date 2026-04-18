package com.example.newsjetpack;

import java.util.List;

/**
 * Mock API interface for news data.
 * In a real app, this would be a Retrofit interface.
 */
public interface NewsApi {

    /**
     * Simulates a network call to fetch news.
     * Adds a small delay to mimic real network latency.
     */
    static List<News> fetchNews() {
        try {
            Thread.sleep(800);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return MockNewsData.getMockNews();
    }
}
