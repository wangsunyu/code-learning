package com.example.news;

import android.content.Context;
import android.os.AsyncTask;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Repository that coordinates network and local data sources.
 *
 * To switch between real API and mock data:
 * - Real API: use retrofit.create(NewsApiService.class)
 * - Mock: use new MockNewsApiService()
 */
public class NewsRepository {

    // Change this to your real API base URL when needed
    private static final String BASE_URL = "https://jsonplaceholder.typicode.com/";

    private final NewsApiService apiService;
    private final AppDatabase database;

    public NewsRepository(Context context) {
        // === Switch between real API and mock here ===
        // Option 1: Real API (requires internet and valid endpoint)
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        // this.apiService = retrofit.create(NewsApiService.class);

        // Option 2: Mock data (guaranteed to work, no internet needed)
        this.apiService = new MockNewsApiService();

        this.database = AppDatabase.getInstance(context);
    }

    /**
     * Load news from network, falling back to cache on failure.
     */
    public void loadNews(final NewsLoadCallback callback) {
        apiService.getNews().enqueue(new Callback<List<News>>() {
            @Override
            public void onResponse(Call<List<News>> call, Response<List<News>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<News> newsList = response.body();
                    // Save to cache
                    saveToCache(newsList);
                    callback.onSuccess(newsList);
                } else {
                    // Fallback to cache
                    List<News> cached = loadFromCache();
                    if (!cached.isEmpty()) {
                        callback.onSuccess(cached);
                    } else {
                        callback.onError("Failed to load news: " + response.code());
                    }
                }
            }

            @Override
            public void onFailure(Call<List<News>> call, Throwable t) {
                // Fallback to cache
                List<News> cached = loadFromCache();
                if (!cached.isEmpty()) {
                    callback.onSuccess(cached);
                } else {
                    callback.onError("Network error: " + t.getMessage());
                }
            }
        });
    }

    /**
     * Load news from local cache only.
     */
    public List<News> loadFromCache() {
        List<NewsEntity> entities = database.newsDao().getAll();
        List<News> result = new ArrayList<>();
        for (NewsEntity entity : entities) {
            result.add(entity.toNews());
        }
        return result;
    }

    /**
     * Save news list to local cache.
     */
    private void saveToCache(final List<News> newsList) {
        new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... voids) {
                List<NewsEntity> entities = new ArrayList<>();
                for (News news : newsList) {
                    entities.add(NewsEntity.fromNews(news));
                }
                database.newsDao().deleteAll();
                database.newsDao().insertAll(entities);
                return null;
            }
        }.execute();
    }

    public interface NewsLoadCallback {
        void onSuccess(List<News> newsList);
        void onError(String errorMessage);
    }
}
