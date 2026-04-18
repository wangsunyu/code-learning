package com.example.day40;

import androidx.lifecycle.ViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.BackpressureStrategy;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.subjects.PublishSubject;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Flowable 的实时搜索 ViewModel。
 * 演示 debounce、distinctUntilChanged、switchMap 和背压控制的组合使用。
 */
public class SearchViewModel extends ViewModel {

    private final PublishSubject<String> querySubject = PublishSubject.create();
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final SearchApi api;

    public SearchViewModel(SearchApi api) {
        this.api = api;
        bindSearchStream();
    }

    private void bindSearchStream() {
        disposables.add(
            querySubject
                .toFlowable(BackpressureStrategy.LATEST)
                .debounce(300, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .switchMap(query -> api.searchRepositories(query)
                    .subscribeOn(Schedulers.io())
                    .toFlowable())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                    results -> { /* update UI */ },
                    error -> { /* log error */ }
                )
        );
    }

    public void onQueryChanged(String query) {
        querySubject.onNext(query);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }

    public interface SearchApi {
        io.reactivex.rxjava3.core.Single<List<Repository>> searchRepositories(String query);
    }

    public static class Repository {
        public final String name;
        public Repository(String name) { this.name = name; }
    }
}
