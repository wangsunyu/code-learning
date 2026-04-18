package com.example.day21;

import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Response;

public class NewsRepository {

    private final NewsApiService apiService;
    private final ArticleDao articleDao;

    public NewsRepository(NewsApiService apiService, ArticleDao articleDao) {
        this.apiService = apiService;
        this.articleDao = articleDao;
    }

    public LiveData<List<ArticleEntity>> getArticles() {
        return articleDao.observeAll();
    }

    public void refresh(Callback callback) {
        apiService.getTopHeadlines("us").enqueue(new retrofit2.Callback<NewsResponse>() {
            @Override
            public void onResponse(Call<NewsResponse> call, Response<NewsResponse> response) {
                if (response.body() != null && response.body().articles != null) {
                    List<ArticleEntity> entities = new ArrayList<>();
                    for (Article article : response.body().articles) {
                        ArticleEntity entity = new ArticleEntity();
                        entity.id = article.id != null ? article.id : article.title;
                        entity.title = article.title;
                        entity.summary = article.summary;
                        entity.imageUrl = article.imageUrl;
                        entity.content = article.content;
                        entity.timestamp = System.currentTimeMillis();
                        entities.add(entity);
                    }
                    new Thread(() -> articleDao.insertAll(entities)).start();
                    callback.onSuccess();
                }
            }

            @Override
            public void onFailure(Call<NewsResponse> call, Throwable t) {
                callback.onFailure(t.getMessage());
            }
        });
    }

    public interface Callback {
        void onSuccess();
        void onFailure(String error);
    }
}
