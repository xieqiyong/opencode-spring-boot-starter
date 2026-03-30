package com.xie.opencode.core.exception;

public class OpenCodeException extends RuntimeException {

    public OpenCodeException(String message) {
        super(message);
    }

    public OpenCodeException(String message, Throwable cause) {
        super(message, cause);
    }
}
