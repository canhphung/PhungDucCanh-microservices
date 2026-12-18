package com.phcanh.returnservice.exception;

/** Dữ liệu/nghiệp vụ sai => 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
