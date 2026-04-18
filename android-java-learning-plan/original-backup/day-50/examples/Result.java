package com.example.day50;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 通用结果封装类，用于封装网络/数据库操作的结果。
 * 包含 Success、Error、Loading 三种状态，支持 map 和 onSuccess 链式操作。
 */
public abstract class Result<T> {

    public static <T> Result<T> loading() {
        return new Loading<>();
    }

    public static <T> Result<T> success(@Nullable T data) {
        return new Success<>(data);
    }

    public static <T> Result<T> error(@NonNull AppError error) {
        return new Error<>(error);
    }

    public abstract boolean isSuccess();
    public abstract boolean isLoading();
    public abstract boolean isError();

    @Nullable
    public abstract T getData();

    @Nullable
    public abstract AppError getError();

    public <R> Result<R> map(@NonNull Mapper<T, R> mapper) {
        if (this instanceof Success) {
            return success(mapper.map(getData()));
        } else if (this instanceof Loading) {
            return loading();
        } else {
            return error(getError());
        }
    }

    public Result<T> onSuccess(@NonNull Action<T> action) {
        if (this instanceof Success) {
            action.run(getData());
        }
        return this;
    }

    private static class Loading<T> extends Result<T> {
        @Override public boolean isSuccess() { return false; }
        @Override public boolean isLoading() { return true; }
        @Override public boolean isError() { return false; }
        @Override @Nullable public T getData() { return null; }
        @Override @Nullable public AppError getError() { return null; }
    }

    private static class Success<T> extends Result<T> {
        @Nullable private final T data;
        Success(@Nullable T data) { this.data = data; }
        @Override public boolean isSuccess() { return true; }
        @Override public boolean isLoading() { return false; }
        @Override public boolean isError() { return false; }
        @Override @Nullable public T getData() { return data; }
        @Override @Nullable public AppError getError() { return null; }
    }

    private static class Error<T> extends Result<T> {
        @NonNull private final AppError error;
        Error(@NonNull AppError error) { this.error = error; }
        @Override public boolean isSuccess() { return false; }
        @Override public boolean isLoading() { return false; }
        @Override public boolean isError() { return true; }
        @Override @Nullable public T getData() { return null; }
        @Override @NonNull public AppError getError() { return error; }
    }

    public interface Mapper<T, R> {
        R map(@Nullable T value);
    }

    public interface Action<T> {
        void run(@Nullable T value);
    }
}
