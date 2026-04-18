package com.example.day51;

import java.io.IOException;

/**
 * Business-level API exception parsed from the uniform response envelope.
 */
public class ApiException extends IOException {
    public final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }
}
