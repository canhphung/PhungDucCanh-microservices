package com.phcanh.orderservice.exception;

/** Dữ liệu/nghiệp vụ sai => 400, message trả nguyên cho khách. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
