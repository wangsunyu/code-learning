package com.example.day51;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import io.reactivex.rxjava3.core.Single;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.CallAdapter;
import retrofit2.Converter;
import retrofit2.Response;
import retrofit2.Retrofit;

/**
 * 自定义 CallAdapter，自动解析统一响应 envelope。
 *
 * <p>假设服务端返回格式：</p>
 * <pre>
 * {
 *   "code": 0,
 *   "message": "ok",
 *   "data": { ... }
 * }
 * </pre>
 *
 * <p>当 code != 0 时抛出 ApiException；HTTP 错误直接透传为 HttpException。</p>
 *
 * <p>与 RxJava3CallAdapterFactory 协同工作：EnvelopeCallAdapterFactory 需先注册，
 * 负责拆 envelope 并将 Call&lt;ApiResult&lt;T&gt;&gt; 转换为 Call&lt;T&gt;；
 * RxJava3CallAdapterFactory 随后将 Call&lt;T&gt; 转换为 Single&lt;T&gt; / Observable&lt;T&gt;。</p>
 */
public class EnvelopeCallAdapterFactory extends CallAdapter.Factory {

    private final Gson gson = new Gson();

    @Override
    public CallAdapter<?, ?> get(@NonNull Type returnType, @NonNull Annotation[] annotations,
                                   @NonNull Retrofit retrofit) {
        // 仅适配 Single<ApiResult<T>> 或 Call<ApiResult<T>> 的返回类型
        if (getRawType(returnType) != Single.class && getRawType(returnType) != Call.class) {
            return null;
        }
        if (!(returnType instanceof ParameterizedType)) {
            throw new IllegalStateException("Return type must be parameterized");
        }
        Type innerType = getParameterUpperBound(0, (ParameterizedType) returnType);
        if (getRawType(innerType) != ApiResult.class) {
            return null;
        }
        if (!(innerType instanceof ParameterizedType)) {
            throw new IllegalStateException("ApiResult must be parameterized");
        }
        Type dataType = getParameterUpperBound(0, (ParameterizedType) innerType);
        Converter<ResponseBody, JsonObject> converter = retrofit.responseBodyConverter(
                JsonObject.class, annotations);
        return new EnvelopeCallAdapter(returnType, dataType, converter, gson);
    }

    private static final class EnvelopeCallAdapter implements CallAdapter<Object, Object> {
        private final Type returnType;
        private final Type dataType;
        private final Converter<ResponseBody, JsonObject> converter;
        private final Gson gson;

        EnvelopeCallAdapter(Type returnType, Type dataType,
                            Converter<ResponseBody, JsonObject> converter, Gson gson) {
            this.returnType = returnType;
            this.dataType = dataType;
            this.converter = converter;
            this.gson = gson;
        }

        @Override
        public Type responseType() {
            return dataType;
        }

        @Override
        public Object adapt(@NonNull Call<Object> call) {
            // 由于 Factory 中已过滤，这里实际只会收到 Call<ApiResult<T>>
            Call<Object> wrappedCall = new EnvelopeCall(call, dataType, converter, gson);
            if (getRawType(returnType) == Call.class) {
                return wrappedCall;
            }
            // 若后续还有 RxJava3CallAdapterFactory，Retrofit 会再次 adapt wrappedCall
            return wrappedCall;
        }
    }

    private static final class EnvelopeCall extends CallDelegate<Object, Object> {
        private final Type dataType;
        private final Converter<ResponseBody, JsonObject> converter;
        private final Gson gson;

        EnvelopeCall(Call<Object> delegate, Type dataType,
                     Converter<ResponseBody, JsonObject> converter, Gson gson) {
            super(delegate);
            this.dataType = dataType;
            this.converter = converter;
            this.gson = gson;
        }

        @Override
        protected void enqueueImpl(retrofit2.Callback<Object> callback) {
            delegate.enqueue(new retrofit2.Callback<Object>() {
                @Override
                public void onResponse(@NonNull Call<Object> call,
                                       @NonNull Response<Object> response) {
                    try {
                        callback.onResponse(call, unwrap(response));
                    } catch (IOException e) {
                        callback.onFailure(call, e);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<Object> call, @NonNull Throwable t) {
                    callback.onFailure(call, t);
                }
            });
        }

        @Override
        protected Response<Object> executeImpl() throws IOException {
            return unwrap(delegate.execute());
        }

        @Override
        public Call<Object> cloneImpl() {
            return new EnvelopeCall(delegate.clone(), dataType, converter, gson);
        }

        private Response<Object> unwrap(Response<Object> response) throws IOException {
            if (!response.isSuccessful() || response.body() == null) {
                return response;
            }
            ResponseBody body = response.raw().body();
            if (body == null) {
                return response;
            }
            JsonObject envelope = converter.convert(body);
            if (envelope == null) {
                throw new IOException("Empty envelope");
            }
            int code = envelope.has("code") ? envelope.get("code").getAsInt() : -1;
            String message = envelope.has("message") ? envelope.get("message").getAsString() : "";
            if (code != 0) {
                throw new ApiException(code, message);
            }
            Object data = null;
            if (envelope.has("data") && !envelope.get("data").isJsonNull()) {
                data = gson.fromJson(envelope.get("data"), dataType);
            }
            //noinspection unchecked
            return Response.success(data, response.raw());
        }
    }

    /**
     * 简化版 Call 代理基类（生产环境建议使用 retrofit2 社区方案或 OkHttp 的 Call 代理模式）
     */
    private static abstract class CallDelegate<TIn, TOut> implements Call<TOut> {
        protected final Call<TIn> delegate;

        CallDelegate(Call<TIn> delegate) {
            this.delegate = delegate;
        }

        @Override public Response<TOut> execute() throws IOException { return executeImpl(); }
        @Override public void enqueue(retrofit2.Callback<TOut> callback) { enqueueImpl(callback); }
        @Override public boolean isExecuted() { return delegate.isExecuted(); }
        @Override public void cancel() { delegate.cancel(); }
        @Override public boolean isCanceled() { return delegate.isCanceled(); }
        @SuppressWarnings("CloneDoesntDeclareCloneNotSupportedException")
        @Override public Call<TOut> clone() { return cloneImpl(); }
        @Override public okhttp3.Request request() { return delegate.request(); }

        protected abstract void enqueueImpl(retrofit2.Callback<TOut> callback);
        protected abstract Response<TOut> executeImpl() throws IOException;
        protected abstract Call<TOut> cloneImpl();
    }
}
