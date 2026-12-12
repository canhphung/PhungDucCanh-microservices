package com.phcanh.inventoryservice.exception;

/**
 * Ném ra khi không tìm thấy dữ liệu theo id.
 * GlobalExceptionHandler sẽ bắt và trả về HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
