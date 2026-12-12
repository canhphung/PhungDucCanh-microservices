package com.phcanh.inventoryservice.exception;

import java.util.Map;

/** Không đủ hàng để giữ: 409, errors có key là variantId. */
public class InsufficientStockException extends RuntimeException {

    private final Map<String, String> errors;

    public InsufficientStockException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
