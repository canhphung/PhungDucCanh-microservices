package com.phcanh.inventoryservice.entity;

/** Không lưu DB, tính từ available và ngưỡng cảnh báo. */
public enum StockLevel {
    IN_STOCK, LOW_STOCK, OUT_OF_STOCK;

    public static StockLevel of(int available, int threshold) {
        if (available <= 0) return OUT_OF_STOCK;
        return available <= threshold ? LOW_STOCK : IN_STOCK;
    }
}
