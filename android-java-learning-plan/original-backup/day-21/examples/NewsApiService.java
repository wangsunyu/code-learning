package com.example.day21;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface NewsApiService {
    @GET("v2/top-headlines")
    Call<NewsResponse> getTopHeadlines(@Query("country") String country);
}

class NewsResponse {
    public List<Article> articles;
}

class Article {
    public String id;
    public String title;
    public String summary;
    public String imageUrl;
    public String content;
    public long timestamp;
}
