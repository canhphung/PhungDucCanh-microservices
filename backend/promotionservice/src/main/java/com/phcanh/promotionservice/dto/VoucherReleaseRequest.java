package com.phcanh.promotionservice.dto;

import jakarta.validation.constraints.NotNull;

/** code + customerId không bắt buộc; có thì đơn chưa có usage sẽ được ghi sẵn dòng RELEASED (chặn redeem đến muộn). */
public record VoucherReleaseRequest(@NotNull(message = "orderId không được để trống") Long orderId,
                                    String code, Long customerId) {}
