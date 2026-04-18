package com.example.day23;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.util.Objects;

/**
 * Production ViewModel demonstrating SavedStateHandle for process-death survival.
 * Stores only lightweight primitives (query string, scroll position).
 * Never stores large lists or bitmaps in the handle.
 */
public final class SearchViewModel extends ViewModel {

    private static final String KEY_QUERY = "search_query";
    private static final String KEY_SCROLL = "scroll_index";

    private final SavedStateHandle handle;
    private final SearchRepository repository;

    public SearchViewModel(@NonNull SavedStateHandle handle,
                           @NonNull SearchRepository repository) {
        this.handle = Objects.requireNonNull(handle);
        this.repository = Objects.requireNonNull(repository);
    }

    /**
     * Exposes the query as LiveData backed by SavedStateHandle.
     * Survives both configuration changes and process death.
     */
    @NonNull
    public LiveData<String> getQuery() {
        return handle.getLiveData(KEY_QUERY, "");
    }

    public void setQuery(@NonNull String query) {
        handle.set(KEY_QUERY, query);
    }

    public void setScrollIndex(int index) {
        handle.set(KEY_SCROLL, index);
    }

    public int getScrollIndex() {
        Integer index = handle.get(KEY_SCROLL);
        return index != null ? index : 0;
    }

    /**
     * Heavy results are fetched from the repository and exposed via a separate
     * LiveData/Flow. They are NOT stored in SavedStateHandle.
     */
    @NonNull
    public LiveData<SearchResult> search(@NonNull String query) {
        return repository.search(query);
    }

    public interface SearchRepository {
        @NonNull
        LiveData<SearchResult> search(@NonNull String query);
    }

    public static final class SearchResult {
        public final int totalCount;
        public SearchResult(int totalCount) { this.totalCount = totalCount; }
    }
}
