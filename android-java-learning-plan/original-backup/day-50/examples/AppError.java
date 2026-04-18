package com.example.day50;

/**
 * 应用层错误分类，用于在 Repository/UseCase 层将原始异常转换为业务可理解的错误类型。
 */
public abstract class AppError {

    public static class NetworkError extends AppError {
        public final String message;
        public NetworkError() { this.message = "网络连接失败，请检查网络设置"; }
    }

    public static class ServerError extends AppError {
        public final int httpCode;
        public final String message;
        public ServerError(int httpCode) {
            this.httpCode = httpCode;
            this.message = "服务器异常 (" + httpCode + ")";
        }
    }

    public static class ParseError extends AppError {
        public final String message;
        public ParseError() { this.message = "数据解析失败"; }
    }

    public static class BusinessError extends AppError {
        public final int code;
        public final String message;
        public BusinessError(int code, String message) {
            this.code = code;
            this.message = message;
        }
    }

    public static class UnknownError extends AppError {
        public final Throwable cause;
        public UnknownError(Throwable cause) { this.cause = cause; }
    }
}
