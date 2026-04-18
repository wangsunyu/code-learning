package com.example.day28;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.util.List;

public class NewsViewModel extends ViewModel {

    private final SavedStateHandle savedStateHandle;
    private final NewsRepository repository;

    private final MutableLiveData<Boolean> _isLoading = new MutableLiveData<>(false);
    public final LiveData<Boolean> isLoading = _isLoading;

    public final LiveData<List<ArticleEntity>> articles;

    public NewsViewModel(SavedStateHandle savedStateHandle, NewsRepository repository) {
        this.savedStateHandle = savedStateHandle;
        this.repository = repository;
        this.articles = repository.getArticles();
    }

    public void refresh() {
        _isLoading.setValue(true);
        repository.refresh(new NewsRepository.Callback() {
            @Override
            public void onSuccess() {
                _isLoading.postValue(false);
            }

            @Override
            public void onFailure(String error) {
                _isLoading.postValue(false);
            }
        });
    }
}
