package com.phcanh.promotionservice.exception;

/** 400 - dữ liệu hoặc điều kiện nghiệp vụ không thỏa (mã hết hạn, chưa đạt tối thiểu...). */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
