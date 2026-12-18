package com.phcanh.promotionservice.service;

import com.phcanh.promotionservice.dto.VoucherLine;
import com.phcanh.promotionservice.entity.DiscountType;
import com.phcanh.promotionservice.entity.Voucher;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiscountCalculatorTest {

    private static Voucher voucher(DiscountType type, long value, Long max, Long brandId, Long categoryId) {
        Voucher v = new Voucher();
        v.setDiscountType(type);
        v.setDiscountValue(BigDecimal.valueOf(value));
        v.setMaxDiscountAmount(max != null ? BigDecimal.valueOf(max) : null);
        v.setBrandId(brandId);
        v.setCategoryId(categoryId);
        return v;
    }

    private static VoucherLine line(long brandId, long categoryId, long total) {
        return new VoucherLine(1L, brandId, categoryId, BigDecimal.valueOf(total));
    }

    @Test
    void percentIsCappedByMaxDiscount() {
        var r = DiscountCalculator.calculate(voucher(DiscountType.PERCENT, 10, 200_000L, null, null),
                List.of(line(1, 1, 2_929_000), line(2, 1, 1_000_000)));
        assertEquals(BigDecimal.valueOf(3_929_000), r.orderAmount());
        assertEquals(BigDecimal.valueOf(200_000), r.discountAmount()); // 10% = 392.900 > trần 200.000
    }

    @Test
    void percentRoundsDownToDong() {
        var r = DiscountCalculator.calculate(voucher(DiscountType.PERCENT, 15, null, null, null), List.of(line(1, 1, 999)));
        assertEquals(BigDecimal.valueOf(149), r.discountAmount()); // 149,85 => 149
    }

    @Test
    void fixedNeverExceedsEligibleAmount() {
        var r = DiscountCalculator.calculate(voucher(DiscountType.FIXED, 500_000, null, 1L, null),
                List.of(line(1, 1, 300_000), line(2, 1, 100_000)));
        assertEquals(BigDecimal.valueOf(300_000), r.discountAmount());
    }

    @Test
    void orderAlwaysKeepsAtLeastOneDong() {
        // Payment từ chối giao dịch 0đ => giảm 100% / giảm cố định >= tiền hàng vẫn để lại 1đ
        var full = DiscountCalculator.calculate(voucher(DiscountType.PERCENT, 100, null, null, null), List.of(line(1, 1, 300_000)));
        assertEquals(BigDecimal.valueOf(299_999), full.discountAmount());
        var fixed = DiscountCalculator.calculate(voucher(DiscountType.FIXED, 500_000, null, null, null), List.of(line(1, 1, 300_000)));
        assertEquals(BigDecimal.valueOf(299_999), fixed.discountAmount());
    }

    @Test
    void onlyLinesInBrandAndCategoryScopeCount() {
        var r = DiscountCalculator.calculate(voucher(DiscountType.PERCENT, 10, null, 1L, 2L),
                List.of(line(1, 2, 1_000_000), line(1, 3, 500_000), line(2, 2, 700_000)));
        assertEquals(BigDecimal.valueOf(2_200_000), r.orderAmount());
        assertEquals(BigDecimal.valueOf(1_000_000), r.eligibleAmount());
        assertEquals(BigDecimal.valueOf(100_000), r.discountAmount());
    }

    @Test
    void nothingInScopeMeansZeroDiscount() {
        var r = DiscountCalculator.calculate(voucher(DiscountType.FIXED, 100_000, null, 9L, null), List.of(line(1, 1, 1_000_000)));
        assertEquals(BigDecimal.ZERO, r.eligibleAmount());
        assertEquals(BigDecimal.ZERO, r.discountAmount());
    }
}
