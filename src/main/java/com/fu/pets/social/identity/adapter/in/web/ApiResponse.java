package com.fu.pets.social.identity.adapter.in.web;

/**
 * Unified response envelope: success is {@code code=0}, failures carry a non-zero code.
 */
public record ApiResponse<T>(int code, String message, T data) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "ok", data);
    }

    public static ApiResponse<Void> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
