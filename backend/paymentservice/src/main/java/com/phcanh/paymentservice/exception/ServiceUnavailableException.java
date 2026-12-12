package com.phcanh.paymentservice.exception;

/** Service phụ thuộc lỗi/không phản hồi, kèm message dễ hiểu cho khách => 503. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
