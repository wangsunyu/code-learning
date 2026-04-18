package com.example.day54;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import io.reactivex.rxjava3.core.Single;

import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * NewsViewModel 单元测试示例。
 */
public class NewsViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private NewsRepository repository;
    private NewsViewModel viewModel;

    @Before
    public void setUp() {
        repository = mock(NewsRepository.class);
        viewModel = new NewsViewModel(repository);
    }

    @Test
    public void refreshSuccess_emitsLoadingThenSuccess() throws Exception {
        List<NewsItem> news = Arrays.asList(new NewsItem("1", "Title"));
        when(repository.refresh()).thenReturn(Single.just(Result.success(news)));

        viewModel.refresh();

        UiState<List<NewsItem>> state = getOrAwaitValue(viewModel.uiState);
        assertTrue(state instanceof UiState.Success);
        verify(repository).refresh();
    }

    @Test
    public void refreshError_emitsLoadingThenError() throws Exception {
        when(repository.refresh()).thenReturn(Single.error(new IOException("network error")));

        viewModel.refresh();

        UiState<List<NewsItem>> state = getOrAwaitValue(viewModel.uiState);
        assertTrue(state instanceof UiState.Error);
    }

    /**
     * LiveData 测试辅助方法：阻塞等待第一个值返回。
     */
    public static <T> T getOrAwaitValue(final LiveData<T> liveData) throws InterruptedException {
        final Object[] data = new Object[1];
        final CountDownLatch latch = new CountDownLatch(1);
        Observer<T> observer = new Observer<T>() {
            @Override
            public void onChanged(T o) {
                data[0] = o;
                latch.countDown();
                liveData.removeObserver(this);
            }
        };
        liveData.observeForever(observer);
        latch.await(2, TimeUnit.SECONDS);
        //noinspection unchecked
        return (T) data[0];
    }
}
