package com.phcanh.inventoryservice.dto;

import com.phcanh.inventoryservice.entity.ReferenceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReservationRequest(
        @NotNull(message = "Thiếu referenceType") ReferenceType referenceType,
        @NotNull(message = "Thiếu referenceId") Long referenceId,
        @NotEmpty(message = "Danh sách giữ hàng trống") List<@NotNull @Valid StockItem> items
) {}
