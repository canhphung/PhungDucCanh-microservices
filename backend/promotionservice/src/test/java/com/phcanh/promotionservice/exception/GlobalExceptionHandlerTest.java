package com.phcanh.promotionservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void businessExceptionsKeepMessageAndStatus() {
        assertEquals(400, handler.handleBadRequest(new BadRequestException("Mã giảm giá đã hết hạn")).getStatusCode().value());
        ResponseEntity<Map<String, Object>> conflict = handler.handleDuplicate(new ConflictException("Mã giảm giá đã tồn tại"));
        assertEquals(409, conflict.getStatusCode().value());
        assertEquals("Mã giảm giá đã tồn tại", conflict.getBody().get("message"));
    }

    @Test
    void unexpectedExceptionHidesInternalMessage() {
        ResponseEntity<Map<String, Object>> r = handler.handleUnexpected(new IllegalStateException("chi tiết nội bộ"));
        assertEquals(500, r.getStatusCode().value());
        assertEquals(500, r.getBody().get("status"));
        assertEquals("Hệ thống đang gặp sự cố, vui lòng thử lại sau", r.getBody().get("message"));
    }
}
