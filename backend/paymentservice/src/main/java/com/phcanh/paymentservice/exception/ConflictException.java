package com.phcanh.paymentservice.exception;

/** 409 - trùng dữ liệu hoặc xung đột trạng thái (giao dịch đã có, đã kết thúc...). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
