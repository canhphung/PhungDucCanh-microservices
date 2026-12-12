package com.phcanh.inventoryservice.exception;

/** 409 - thao tác không hợp lệ với trạng thái hiện tại (vd xuất hàng đã trả lại kho). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
