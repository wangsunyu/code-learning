package com.example.day22;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.viewmodel.CreationExtras;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Minimal MVI example showing unidirectional data flow.
 * Events are sealed, state is immutable, and the reducer is a pure function.
 * In production you would back this with StateFlow and a coroutine.
 */
public final class MviCounterViewModel extends ViewModel {

    private final Executor mainExecutor; // simulates Dispatchers.Main
    private final AtomicInteger state = new AtomicInteger(0);
    private UiListener uiListener;

    public MviCounterViewModel(@NonNull Executor mainExecutor) {
        this.mainExecutor = Objects.requireNonNull(mainExecutor);
    }

    public void setUiListener(@NonNull UiListener listener) {
        this.uiListener = listener;
        emit(new CounterState(state.get(), false, null));
    }

    public void onEvent(@NonNull CounterEvent event) {
        Objects.requireNonNull(event);
        int current = state.get();
        int next = reduce(current, event);
        if (state.compareAndSet(current, next)) {
            emit(new CounterState(next, false, null));
        }
    }

    /**
     * Pure reducer: given a state and an event, returns the next state.
     * No side effects, no Android classes, fully unit-testable.
     */
    private int reduce(int current, @NonNull CounterEvent event) {
        if (event instanceof Increment) {
            return current + ((Increment) event).delta;
        } else if (event instanceof Decrement) {
            return current - ((Decrement) event).delta;
        } else if (event instanceof Reset) {
            return 0;
        }
        return current;
    }

    private void emit(@NonNull CounterState s) {
        if (uiListener != null) {
            mainExecutor.execute(() -> uiListener.render(s));
        }
    }

    @Override
    protected void onCleared() {
        uiListener = null;
    }

    public interface UiListener {
        void render(@NonNull CounterState state);
    }

    public static final class CounterState {
        public final int count;
        public final boolean isLoading;
        public final String error;

        public CounterState(int count, boolean isLoading, String error) {
            this.count = count;
            this.isLoading = isLoading;
            this.error = error;
        }
    }

    // Sealed-ish event hierarchy
    public static abstract class CounterEvent {}
    public static final class Increment extends CounterEvent {
        public final int delta;
        public Increment(int delta) { this.delta = delta; }
    }
    public static final class Decrement extends CounterEvent {
        public final int delta;
        public Decrement(int delta) { this.delta = delta; }
    }
    public static final class Reset extends CounterEvent {}
}
