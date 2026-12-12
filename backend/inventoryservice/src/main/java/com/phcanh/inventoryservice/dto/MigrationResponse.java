package com.phcanh.inventoryservice.dto;

/** Kết quả chép tồn kho từ Product: số biến thể tạo mới, số đã có dòng nên bỏ qua, tổng số đôi đã chép. */
public record MigrationResponse(int created, int skipped, int totalQuantity) {}
