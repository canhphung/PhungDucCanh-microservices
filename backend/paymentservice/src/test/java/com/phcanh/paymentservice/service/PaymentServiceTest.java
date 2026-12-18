package com.phcanh.paymentservice.service;

import com.phcanh.paymentservice.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentServiceTest {

    @Test
    void fromAfterToIsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> PaymentService.checkRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)));
        assertDoesNotThrow(() -> PaymentService.checkRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1)));
        assertDoesNotThrow(() -> PaymentService.checkRange(null, LocalDate.of(2026, 1, 1)));
    }
}
