package com.phcanh.productservice.exception;

/** 400 - dữ liệu/nghiệp vụ sai, message do mình viết nên trả thẳng cho client. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
