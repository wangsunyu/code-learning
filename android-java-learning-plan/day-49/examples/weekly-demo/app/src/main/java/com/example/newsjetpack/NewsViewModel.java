package com.example.newsjetpack;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

public class NewsViewModel extends AndroidViewModel {

    private final NewsRepository repository;

    public NewsViewModel(@NonNull Application application) {
        super(application);
        repository = new NewsRepository(application);
    }

    public LiveData<List<News>> getAllNews() {
        return repository.getAllNews();
    }

    public LiveData<List<News>> getFavoriteNews() {
        return repository.getFavoriteNews();
    }

    public LiveData<News> getNewsById(int id) {
        return repository.getNewsById(id);
    }

    public LiveData<Boolean> getIsLoading() {
        return repository.getIsLoading();
    }

    public void refreshNews(Runnable onComplete) {
        repository.refreshNews(onComplete);
    }

    public void setFavorite(int newsId, boolean favorite) {
        repository.setFavorite(newsId, favorite);
    }
}
