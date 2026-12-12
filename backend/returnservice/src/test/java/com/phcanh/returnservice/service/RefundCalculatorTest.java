package com.phcanh.returnservice.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RefundCalculatorTest {

    private static BigDecimal d(long v) {
        return BigDecimal.valueOf(v);
    }

    @Test
    void proportionalSharesVoucherDiscount() {
        // Đơn 1.000.000 tiền hàng, giảm 100.000 => trả hàng 400.000 được hoàn 360.000
        assertEquals(d(360000), RefundCalculator.proportional(d(400000), d(1000000), d(900000)));
    }

    @Test
    void proportionalRoundsHalfUpToDong() {
        // 3 đôi 100.000, giảm 1 => total 299.999; trả 1 đôi = 99.999,666... => 100.000
        assertEquals(d(100000), RefundCalculator.proportional(d(100000), d(300000), d(299999)));
    }

    @Test
    void lastReturnRefundsTheRemainderSoTotalMatchesPaid() {
        BigDecimal first = RefundCalculator.atApprove(d(100000), d(300000), d(299999), false, BigDecimal.ZERO);
        BigDecimal second = RefundCalculator.atApprove(d(100000), d(300000), d(299999), false, first);
        BigDecimal last = RefundCalculator.atApprove(d(100000), d(300000), d(299999), true, first.add(second));
        assertEquals(d(99999), last);
        assertEquals(d(299999), first.add(second).add(last));
    }

    @Test
    void zeroItemsAmountGivesZero() {
        assertEquals(BigDecimal.ZERO, RefundCalculator.proportional(d(0), d(0), d(0)));
    }
}
