package com.phcanh.paymentservice.exception;

/** 400 - dữ liệu hoặc yêu cầu nghiệp vụ không hợp lệ. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
