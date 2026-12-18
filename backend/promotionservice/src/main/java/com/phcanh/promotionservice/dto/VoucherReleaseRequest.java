package com.phcanh.promotionservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** code + customerId không bắt buộc; có thì đơn chưa có usage sẽ được ghi sẵn dòng RELEASED (chặn redeem đến muộn). */
public record VoucherReleaseRequest(@NotNull(message = "orderId không được để trống") @Positive(message = "orderId phải lớn hơn 0") Long orderId,
                                    @Size(max = 30, message = "Mã tối đa 30 ký tự") String code,
                                    @Positive(message = "customerId phải lớn hơn 0") Long customerId) {}
