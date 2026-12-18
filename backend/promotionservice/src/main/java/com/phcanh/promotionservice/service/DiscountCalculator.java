package com.phcanh.promotionservice.service;

import com.phcanh.promotionservice.dto.VoucherLine;
import com.phcanh.promotionservice.entity.DiscountType;
import com.phcanh.promotionservice.entity.Voucher;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/** Hàm thuần tính tiền giảm, dùng chung cho validate và redeem. Không kiểm tra hạn/lượt. */
public final class DiscountCalculator {

    public record Result(BigDecimal orderAmount, BigDecimal eligibleAmount, BigDecimal discountAmount) {}

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private DiscountCalculator() {
    }

    public static Result calculate(Voucher v, List<VoucherLine> items) {
        BigDecimal order = BigDecimal.ZERO, eligible = BigDecimal.ZERO;
        for (VoucherLine line : items) {
            order = order.add(line.lineTotal());
            // Mã chỉ áp cho thương hiệu/loại giày đã chọn; null = không giới hạn
            boolean inScope = (v.getBrandId() == null || Objects.equals(v.getBrandId(), line.brandId()))
                    && (v.getCategoryId() == null || Objects.equals(v.getCategoryId(), line.categoryId()));
            if (inScope) eligible = eligible.add(line.lineTotal());
        }

        BigDecimal discount;
        if (v.getDiscountType() == DiscountType.PERCENT) {
            discount = eligible.multiply(v.getDiscountValue()).divide(HUNDRED, 0, RoundingMode.DOWN);
            if (v.getMaxDiscountAmount() != null) discount = discount.min(v.getMaxDiscountAmount());
        } else {
            discount = v.getDiscountValue();
        }
        // Làm tròn xuống tới đồng, không bao giờ giảm quá tiền hàng đủ điều kiện.
        // Đơn luôn còn ít nhất 1đ: Payment từ chối giao dịch 0đ nên đơn 0đ không thanh toán/hoàn thành được
        discount = discount.min(eligible).min(order.subtract(BigDecimal.ONE).max(BigDecimal.ZERO))
                .setScale(0, RoundingMode.DOWN);
        return new Result(order, eligible, discount);
    }
}
