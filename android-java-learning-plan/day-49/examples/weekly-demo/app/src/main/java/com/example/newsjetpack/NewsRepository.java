package com.example.newsjetpack;

import android.app.Application;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NewsRepository {

    private final NewsDao newsDao;
    private final ExecutorService executor;
    private final MediatorLiveData<List<News>> allNews;
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    public NewsRepository(Application application) {
        AppDatabase db = AppDatabase.getInstance(application);
        newsDao = db.newsDao();
        executor = Executors.newSingleThreadExecutor();

        allNews = new MediatorLiveData<>();
        allNews.addSource(newsDao.getAllNews(), entities -> {
            if (entities != null) {
                List<News> newsList = new ArrayList<>();
                for (NewsEntity entity : entities) {
                    newsList.add(entity.toNews());
                }
                allNews.setValue(newsList);
            }
        });
    }

    public LiveData<List<News>> getAllNews() {
        return allNews;
    }

    public LiveData<List<News>> getFavoriteNews() {
        MediatorLiveData<List<News>> result = new MediatorLiveData<>();
        result.addSource(newsDao.getFavoriteNews(), entities -> {
            if (entities != null) {
                List<News> newsList = new ArrayList<>();
                for (NewsEntity entity : entities) {
                    newsList.add(entity.toNews());
                }
                result.setValue(newsList);
            }
        });
        return result;
    }

    public LiveData<News> getNewsById(int id) {
        MediatorLiveData<News> result = new MediatorLiveData<>();
        result.addSource(newsDao.getNewsById(id), entity -> {
            if (entity != null) {
                result.setValue(entity.toNews());
            }
        });
        return result;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public void refreshNews(Runnable onComplete) {
        isLoading.postValue(true);
        executor.execute(() -> {
            try {
                List<News> newsList = NewsApi.fetchNews();
                List<NewsEntity> entities = new ArrayList<>();
                for (News news : newsList) {
                    entities.add(NewsEntity.fromNews(news));
                }
                newsDao.deleteNonFavorites();
                newsDao.insertAll(entities);
            } finally {
                isLoading.postValue(false);
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    public void setFavorite(int newsId, boolean favorite) {
        executor.execute(() -> newsDao.setFavorite(newsId, favorite));
    }
}
