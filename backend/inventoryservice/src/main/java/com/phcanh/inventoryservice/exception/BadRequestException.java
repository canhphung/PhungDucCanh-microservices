package com.phcanh.inventoryservice.exception;

/** 400 - dữ liệu gửi lên sai nghiệp vụ (vd thiếu referenceId khi nhập hàng hoàn). */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
