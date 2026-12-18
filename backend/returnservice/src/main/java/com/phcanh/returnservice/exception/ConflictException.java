package com.phcanh.returnservice.exception;

/** Xung đột trạng thái (chuyển trạng thái không hợp lệ, hết hàng...) => 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
