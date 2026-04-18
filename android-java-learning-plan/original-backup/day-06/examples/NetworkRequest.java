package com.example.day06;

import java.util.HashMap;
import java.util.Map;

/**
 * Builder 模式示例：NetworkRequest
 * 将复杂对象的构造与表示分离，支持链式调用和参数校验。
 */
public class NetworkRequest {
    private final String url;
    private final String method;
    private final Map<String, String> headers;
    private final byte[] body;
    private final int timeoutMs;
    private final int retryCount;

    private NetworkRequest(Builder builder) {
        this.url = builder.url;
        this.method = builder.method;
        this.headers = new HashMap<>(builder.headers);
        this.body = builder.body;
        this.timeoutMs = builder.timeoutMs;
        this.retryCount = builder.retryCount;
    }

    public static class Builder {
        private String url;
        private String method = "GET";
        private Map<String, String> headers = new HashMap<>();
        private byte[] body;
        private int timeoutMs = 10000;
        private int retryCount = 0;

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder method(String method) {
            this.method = method;
            return this;
        }

        public Builder addHeader(String key, String value) {
            this.headers.put(key, value);
            return this;
        }

        public Builder body(byte[] body) {
            this.body = body;
            return this;
        }

        public Builder timeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
            return this;
        }

        public Builder retryCount(int retryCount) {
            this.retryCount = retryCount;
            return this;
        }

        public NetworkRequest build() {
            if (url == null || url.isEmpty()) {
                throw new IllegalArgumentException("URL is required");
            }
            if (!"GET".equals(method) && !"POST".equals(method)) {
                throw new IllegalArgumentException("Unsupported method: " + method);
            }
            return new NetworkRequest(this);
        }
    }
}
