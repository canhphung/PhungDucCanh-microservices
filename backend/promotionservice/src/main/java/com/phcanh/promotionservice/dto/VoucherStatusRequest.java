package com.phcanh.promotionservice.dto;

import com.phcanh.promotionservice.entity.VoucherStatus;
import jakarta.validation.constraints.NotNull;

public record VoucherStatusRequest(@NotNull(message = "Thiếu trạng thái") VoucherStatus status) {}
