package com.example.day43;

import com.example.news.NewsRepository;

import java.util.List;

/**
 * NewsRepository 的 Fake 实现，用于测试。
 *
 * Fake 与 Mock 的区别：
 * - Fake 是一个轻量级但功能真实的工作实现（这里是内存存储）。
 * - Mock 是一个行为可控的替身，通常用于验证调用次数和参数。
 *
 * 在 ViewModel 测试中，优先使用 Fake 可以让测试更稳定、更易读，
 * 且不会因为 Repository 内部方法重命名而导致测试大面积失效。
 */
public class NewsRepositoryFake implements NewsRepository {

    private List<String> headlines;
    private RuntimeException exceptionToThrow;

    public void setHeadlines(List<String> headlines) {
        this.headlines = headlines;
        this.exceptionToThrow = null;
    }

    public void setException(RuntimeException exception) {
        this.exceptionToThrow = exception;
        this.headlines = null;
    }

    @Override
    public List<String> fetchHeadlines() {
        if (exceptionToThrow != null) {
            throw exceptionToThrow;
        }
        return headlines != null ? headlines : List.of();
    }
}
