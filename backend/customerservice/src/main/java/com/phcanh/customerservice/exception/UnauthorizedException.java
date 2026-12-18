package com.phcanh.customerservice.exception;

/** Sai email hoặc mật khẩu khi đăng nhập. GlobalExceptionHandler trả về HTTP 401. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
