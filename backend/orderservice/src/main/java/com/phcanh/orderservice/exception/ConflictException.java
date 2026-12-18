package com.phcanh.orderservice.exception;

/** Xung đột trạng thái (chuyển trạng thái sai, đơn không còn chờ...) => 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
