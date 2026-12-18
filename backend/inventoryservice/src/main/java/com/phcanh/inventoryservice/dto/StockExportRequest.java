package com.phcanh.inventoryservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Xuất kho thủ công (hỏng, mất, kiểm kê thiếu), bắt buộc ghi lý do. */
public record StockExportRequest(
        @NotNull(message = "Thiếu variantId") @Positive(message = "variantId phải > 0") Long variantId,
        @NotNull(message = "Thiếu số lượng") @Min(value = 1, message = "Số lượng phải >= 1") Integer quantity,
        @NotBlank(message = "Phải nhập lý do xuất kho") @Size(max = 255, message = "Lý do tối đa 255 ký tự") String note
) {}
