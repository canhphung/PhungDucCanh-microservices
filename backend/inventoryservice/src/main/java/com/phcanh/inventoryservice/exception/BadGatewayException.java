package com.phcanh.inventoryservice.exception;

/** 502 - Service phụ thuộc trả về dữ liệu không dùng được (vd body rỗng). */
public class BadGatewayException extends RuntimeException {

    public BadGatewayException(String message) {
        super(message);
    }
}
