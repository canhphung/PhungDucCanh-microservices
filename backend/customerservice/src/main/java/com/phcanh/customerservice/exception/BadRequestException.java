package com.phcanh.customerservice.exception;

/** Dữ liệu/nghiệp vụ sai. GlobalExceptionHandler trả về HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
