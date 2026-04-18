package com.example.day06;

import java.util.List;

/**
 * 简化版 OkHttp 拦截器责任链演示。
 */
public interface Interceptor {
    Response intercept(Chain chain);

    interface Chain {
        Request request();
        Response proceed(Request request);
    }
}

class RealInterceptorChain implements Interceptor.Chain {
    private final List<Interceptor> interceptors;
    private final Request request;
    private final int index;

    RealInterceptorChain(List<Interceptor> interceptors, Request request, int index) {
        this.interceptors = interceptors;
        this.request = request;
        this.index = index;
    }

    @Override
    public Request request() {
        return request;
    }

    @Override
    public Response proceed(Request request) {
        if (index >= interceptors.size()) {
            // 模拟最终的网络响应
            return new Response(request.url, 200, "OK");
        }
        RealInterceptorChain next = new RealInterceptorChain(interceptors, request, index + 1);
        Interceptor interceptor = interceptors.get(index);
        return interceptor.intercept(next);
    }
}

class Request {
    final String url;
    Request(String url) { this.url = url; }
}

class Response {
    final String url;
    final int code;
    final String body;
    Response(String url, int code, String body) {
        this.url = url; this.code = code; this.body = body;
    }
}
