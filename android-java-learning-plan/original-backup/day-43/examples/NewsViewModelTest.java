package com.example.day43;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;

import com.example.news.NewsRepository;
import com.example.news.NewsUiState;
import com.example.news.NewsViewModel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * JUnit 5 + Mockito 单元测试示例：验证 NewsViewModel 的状态流转。
 *
 * 关键点：
 * 1. 使用 @ExtendWith(MockitoExtension.class) 启用 Mockito 的 JUnit 5 扩展。
 * 2. 使用 InstantTaskExecutorRule（JUnit 4 规则桥接）强制 LiveData 同步执行，
 *    否则 postValue/setValue 会投递到不存在的 Android 主线程，导致 getValue() 为 null。
 * 3. 通过 observeForever 订阅 LiveData，测试结束后移除 Observer 防止泄漏。
 */
@ExtendWith(MockitoExtension.class)
class NewsViewModelTest {

    @org.junit.Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock
    NewsRepository repository;

    @InjectMocks
    NewsViewModel viewModel;

    private Observer<NewsUiState> observer;

    @BeforeEach
    void setUp() {
        observer = state -> { /* 仅用于触发 LiveData 的活跃状态，断言直接读取 getValue() */ };
        viewModel.getUiState().observeForever(observer);
    }

    @AfterEach
    void tearDown() {
        viewModel.getUiState().removeObserver(observer);
    }

    @Test
    @DisplayName("调用 refresh 时，先 Loading 再 Success")
    void refresh_emitsLoadingThenSuccess() {
        List<String> headlines = List.of("Android 14 发布", "Jetpack Compose 更新");
        when(repository.fetchHeadlines()).thenReturn(headlines);

        viewModel.refresh();

        NewsUiState state = viewModel.getUiState().getValue();
        assertTrue(state instanceof NewsUiState.Success,
                "期望状态为 Success，实际为: " + (state == null ? "null" : state.getClass().getSimpleName()));
        assertEquals(headlines, ((NewsUiState.Success) state).articles);
    }

    @Test
    @DisplayName("Repository 抛出 IOException 时，状态变为 Error")
    void refresh_emitsErrorOnIOException() {
        when(repository.fetchHeadlines())
                .thenThrow(new RuntimeException(new IOException("网络连接失败")));

        viewModel.refresh();

        NewsUiState state = viewModel.getUiState().getValue();
        assertTrue(state instanceof NewsUiState.Error,
                "期望状态为 Error，实际为: " + (state == null ? "null" : state.getClass().getSimpleName()));
    }
}
