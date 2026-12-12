package com.phcanh.returnservice.exception;

/** Service phụ thuộc lỗi sau khi đã làm xong một phần việc, kèm message hướng dẫn => 502. */
public class BadGatewayException extends RuntimeException {
    public BadGatewayException(String message) {
        super(message);
    }
}
