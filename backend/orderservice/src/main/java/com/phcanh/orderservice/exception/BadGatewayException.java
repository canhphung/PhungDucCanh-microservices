package com.phcanh.orderservice.exception;

/** Service khác trả dữ liệu rỗng/không dùng được => 502. */
public class BadGatewayException extends RuntimeException {
    public BadGatewayException(String message) {
        super(message);
    }
}
