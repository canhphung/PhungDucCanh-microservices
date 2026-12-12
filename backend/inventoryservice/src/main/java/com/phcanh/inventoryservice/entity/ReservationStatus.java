package com.phcanh.inventoryservice.entity;

/** RESERVED: đang giữ (tính vào stocks.reserved). COMMITTED: đã xuất kho. RELEASED: đã trả lại kho. */
public enum ReservationStatus {
    RESERVED, COMMITTED, RELEASED
}
