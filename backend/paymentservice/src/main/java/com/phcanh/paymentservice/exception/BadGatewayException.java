package com.phcanh.paymentservice.exception;

/** 502 - Service phụ thuộc trả về dữ liệu rỗng/không dùng được. */
public class BadGatewayException extends RuntimeException {

    public BadGatewayException(String message) {
        super(message);
    }
}
