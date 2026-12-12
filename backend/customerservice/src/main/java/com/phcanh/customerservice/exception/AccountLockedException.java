package com.phcanh.customerservice.exception;

/** Tài khoản bị Admin khóa. GlobalExceptionHandler trả về HTTP 403. */
public class AccountLockedException extends RuntimeException {

    public AccountLockedException(String message) {
        super(message);
    }
}
