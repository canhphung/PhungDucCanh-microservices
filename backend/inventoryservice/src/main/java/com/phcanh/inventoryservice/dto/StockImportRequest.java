package com.phcanh.inventoryservice.dto;

import com.phcanh.inventoryservice.entity.ReferenceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Không có reference = nhập từ nhà cung cấp (IMPORT). referenceType=RETURN = nhập hàng hoàn (RETURN_IN). */
public record StockImportRequest(
        @NotEmpty(message = "Danh sách nhập kho trống")
        @Size(max = 100, message = "Tối đa 100 biến thể mỗi lần") List<@NotNull @Valid StockItem> items,
        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự") String note,
        ReferenceType referenceType,
        @Positive(message = "referenceId phải > 0") Long referenceId
) {}
