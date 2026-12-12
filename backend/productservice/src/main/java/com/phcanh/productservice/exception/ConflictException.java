package com.phcanh.productservice.exception;

/** 409 - dữ liệu trùng theo quy tắc nghiệp vụ (đã đánh giá mẫu này, trùng size trong bảng quy đổi). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
