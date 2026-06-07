package com.edgechat;

public class ApiError extends RuntimeException {
    private final int status;

    public ApiError(String message) {
        this(message, 400);
    }

    public ApiError(String message, int status) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
