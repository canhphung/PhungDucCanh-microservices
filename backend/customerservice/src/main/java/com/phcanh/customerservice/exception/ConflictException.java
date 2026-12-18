package com.phcanh.customerservice.exception;

/** Trùng dữ liệu hoặc xung đột trạng thái. GlobalExceptionHandler trả về HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
