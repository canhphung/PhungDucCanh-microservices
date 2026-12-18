package com.phcanh.promotionservice.exception;

/** 409 - trùng dữ liệu hoặc xung đột trạng thái (mã đã tồn tại, mã đã được dùng...). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
