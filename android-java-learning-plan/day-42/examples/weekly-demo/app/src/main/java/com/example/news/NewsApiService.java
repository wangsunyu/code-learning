package com.example.news;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;

/**
 * Retrofit interface for a real news API.
 *
 * To switch to real network:
 * 1. Change BASE_URL in NewsRepository to your API endpoint.
 * 2. Update method signatures to match your API response.
 *
 * Example using jsonplaceholder (mock posts):
 *   @GET("posts")
 *   Call<List<News>> getPosts();
 */
public interface NewsApiService {

    @GET("posts")
    Call<List<News>> getNews();
}
