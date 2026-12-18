package com.phcanh.returnservice.service;

import com.phcanh.returnservice.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ReturnServiceTest {

    // Kiểm tra ngày chạy trước khi đụng tới repository/client nên truyền null được
    private final ReturnService service = new ReturnService(null, null, null, null, null);

    @Test
    void fromAfterToIs400() {
        LocalDate from = LocalDate.of(2026, 2, 1), to = LocalDate.of(2026, 1, 1);
        assertThrows(BadRequestException.class, () -> service.search(null, null, null, null, from, to, 0, 20));
        assertThrows(BadRequestException.class, () -> service.stats(from, to));
    }
}
