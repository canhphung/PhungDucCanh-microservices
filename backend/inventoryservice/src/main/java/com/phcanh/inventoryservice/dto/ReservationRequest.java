package com.phcanh.inventoryservice.dto;

import com.phcanh.inventoryservice.entity.ReferenceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReservationRequest(
        @NotNull(message = "Thiếu referenceType") ReferenceType referenceType,
        @NotNull(message = "Thiếu referenceId") @Positive(message = "referenceId phải > 0") Long referenceId,
        @NotEmpty(message = "Danh sách giữ hàng trống")
        @Size(max = 100, message = "Tối đa 100 biến thể mỗi lần") List<@NotNull @Valid StockItem> items
) {}
