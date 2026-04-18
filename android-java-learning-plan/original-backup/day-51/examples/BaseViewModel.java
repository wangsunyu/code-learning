package com.example.day51;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.functions.Consumer;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Base ViewModel，管理单一 UI 状态流和 RxJava Disposable。
 *
 * <p>不持有任何 View（Activity/Fragment）强引用，通过 LiveData 向 UI 层单向发射状态。</p>
 *
 * @param <T> UI 数据类型
 */
public abstract class BaseViewModel<T> extends ViewModel {

    protected final CompositeDisposable disposables = new CompositeDisposable();

    protected final MutableLiveData<UiState<T>> _uiState = new MutableLiveData<>();
    public final LiveData<UiState<T>> uiState = _uiState;

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }

    protected void setLoading() {
        _uiState.setValue(UiState.loading());
    }

    protected void setSuccess(@NonNull T data) {
        _uiState.setValue(UiState.success(data));
    }

    protected void setError(@NonNull Throwable error) {
        _uiState.setValue(UiState.error(error.getMessage()));
    }

    /**
     * 辅助方法：自动将 Single 订阅并加入 CompositeDisposable 管理。
     */
    protected void launch(@NonNull Single<T> single,
                          @NonNull Consumer<? super T> onSuccess,
                          @NonNull Consumer<? super Throwable> onError) {
        Disposable d = single.subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(onSuccess, onError);
        disposables.add(d);
    }
}
