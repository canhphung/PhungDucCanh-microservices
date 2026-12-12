package com.phcanh.promotionservice.dto;

import java.math.BigDecimal;

/** orderAmount: tổng tiền hàng; eligibleAmount: phần thuộc phạm vi mã; discountAmount: số tiền giảm. */
public record VoucherValidateResponse(Long voucherId, String code, BigDecimal orderAmount,
                                      BigDecimal eligibleAmount, BigDecimal discountAmount) {}
