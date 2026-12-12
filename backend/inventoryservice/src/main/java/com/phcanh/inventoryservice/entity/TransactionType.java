package com.phcanh.inventoryservice.entity;

/** IMPORT, RETURN_IN, MIGRATION: cộng on_hand. EXPORT, ORDER_OUT: trừ on_hand. */
public enum TransactionType {
    IMPORT, EXPORT, ORDER_OUT, RETURN_IN, MIGRATION
}
