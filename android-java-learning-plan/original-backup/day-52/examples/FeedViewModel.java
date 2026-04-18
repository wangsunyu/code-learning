package com.example.day52;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelKt;
import androidx.paging.Pager;
import androidx.paging.PagingConfig;
import androidx.paging.PagingData;
import androidx.paging.rxjava3.PagingRx;

import com.example.core.db.CollectionDao;
import com.example.core.db.entity.FeedItemEntity;
import com.example.core.network.ApiService;

import io.reactivex.rxjava3.core.Flowable;
import kotlinx.coroutines.CoroutineScope;

/**
 * Feed 列表 ViewModel，使用 Paging 3 + RemoteMediator 构造分页流。
 */
public class FeedViewModel extends ViewModel {

    private final Flowable<PagingData<FeedItemEntity>> pagingDataFlow;

    public FeedViewModel(@NonNull ApiService apiService,
                         @NonNull CollectionDao collectionDao,
                         @NonNull String category) {
        PagingConfig config = new PagingConfig(
                20,      // pageSize
                10,      // prefetchDistance
                false,   // enablePlaceholders
                20,      // initialLoadSize
                60       // maxSize
        );

        FeedRemoteMediator mediator = new FeedRemoteMediator(apiService, collectionDao, category);

        Pager<Integer, FeedItemEntity> pager = new Pager<>(
                config,
                null, // initialKey
                mediator,
                collectionDao::getFeedPagingSource
        );

        CoroutineScope scope = ViewModelKt.getViewModelScope(this);
        pagingDataFlow = PagingRx.getFlowable(pager, scope);
    }

    public Flowable<PagingData<FeedItemEntity>> getPagingDataFlow() {
        return pagingDataFlow;
    }
}
