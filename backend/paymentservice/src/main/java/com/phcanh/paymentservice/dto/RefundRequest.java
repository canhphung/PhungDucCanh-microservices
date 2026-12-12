package com.phcanh.paymentservice.dto;

import com.phcanh.paymentservice.entity.RefundSource;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Order (hủy đơn đã trả tiền) hoặc Return (trả hàng) gọi. */
public record RefundRequest(
        @NotNull(message = "orderId không được để trống") Long orderId,
        @NotNull(message = "Nguồn hoàn tiền là bắt buộc") RefundSource source,
        Long returnRequestId,
        @NotNull(message = "Số tiền hoàn là bắt buộc") @Positive(message = "Số tiền hoàn phải lớn hơn 0") BigDecimal amount,
        @Size(max = 255, message = "Lý do tối đa 255 ký tự") String reason
) {}
