package com.example.day52;

import androidx.annotation.NonNull;
import androidx.paging.ExperimentalPagingApi;
import androidx.paging.LoadType;
import androidx.paging.PagingState;
import androidx.paging.rxjava3.RxRemoteMediator;

import com.example.core.db.CollectionDao;
import com.example.core.db.entity.FeedItemEntity;
import com.example.core.network.ApiService;

import java.io.IOException;
import java.util.List;

import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import retrofit2.HttpException;

/**
 * RemoteMediator，从网络加载 Feed 分页数据并持久化到 Room。
 *
 * <p>REFRESH 时清空本地缓存并写入新数据；APPEND 时追加写入下一页。</p>
 */
@OptIn(markerClass = ExperimentalPagingApi.class)
public class FeedRemoteMediator extends RxRemoteMediator<Integer, FeedItemEntity> {

    private final ApiService apiService;
    private final CollectionDao collectionDao;
    private final String category;
    private String nextCursor = null;

    public FeedRemoteMediator(@NonNull ApiService apiService,
                              @NonNull CollectionDao collectionDao,
                              @NonNull String category) {
        this.apiService = apiService;
        this.collectionDao = collectionDao;
        this.category = category;
    }

    @NonNull
    @Override
    public Single<MediatorResult> loadSingle(@NonNull LoadType loadType,
                                             @NonNull PagingState<Integer, FeedItemEntity> state) {
        if (loadType == LoadType.PREPEND) {
            return Single.just(new MediatorResult.Success(true));
        }

        final String cursor = (loadType == LoadType.REFRESH) ? null : nextCursor;

        return apiService.getFeed(cursor, category, 20)
                .subscribeOn(Schedulers.io())
                .map(response -> {
                    List<FeedItemEntity> items = response.getData().items;
                    nextCursor = response.getData().pagination.nextCursor;
                    return items;
                })
                .flatMap(items -> {
                    if (loadType == LoadType.REFRESH) {
                        return collectionDao.deleteAllFeedItems()
                                .andThen(collectionDao.insertAll(items))
                                .toSingleDefault(items);
                    } else {
                        return collectionDao.insertAll(items)
                                .toSingleDefault(items);
                    }
                })
                .map(items -> new MediatorResult.Success(nextCursor == null))
                .onErrorReturn(e -> {
                    if (e instanceof IOException || e instanceof HttpException) {
                        return new MediatorResult.Error(e);
                    }
                    throw new RuntimeException(e);
                });
    }
}
