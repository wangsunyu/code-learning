package com.example.day52;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.example.core.arch.BaseViewModel;
import com.example.core.arch.SingleLiveEvent;
import com.example.core.db.CollectionDao;
import com.example.core.network.ApiService;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * 收藏 ViewModel，实现乐观更新策略。
 *
 * <p>用户点击收藏后，本地 Room 立即更新并刷新 UI；后台同步网络状态；
 * 若网络失败，回滚本地状态并通过 SingleLiveEvent 通知 UI 显示重试 Snackbar。</p>
 */
public class CollectionViewModel extends BaseViewModel<Object> {

    private final ApiService apiService;
    private final CollectionDao collectionDao;

    private final SingleLiveEvent<String> _rollbackEvent = new SingleLiveEvent<>();
    public final LiveData<String> rollbackEvent = _rollbackEvent;

    public CollectionViewModel(@NonNull ApiService apiService,
                               @NonNull CollectionDao collectionDao) {
        this.apiService = apiService;
        this.collectionDao = collectionDao;
    }

    /**
     * 乐观更新收藏状态。
     *
     * @param itemId 内容 ID
     * @param target true 表示收藏，false 表示取消收藏
     */
    public void toggleFavorite(@NonNull String itemId, boolean target) {
        disposables.add(
                collectionDao.setFavorite(itemId, target)
                        .andThen(apiService.toggleCollection(itemId, target ? "add" : "remove")
                                .ignoreElement())
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribe(
                                () -> { /* 成功，UI 已提前更新 */ },
                                error -> {
                                    // 回滚本地状态
                                    collectionDao.setFavorite(itemId, !target)
                                            .subscribeOn(Schedulers.io())
                                            .subscribe();
                                    _rollbackEvent.setValue(itemId);
                                }
                        )
        );
    }
}
