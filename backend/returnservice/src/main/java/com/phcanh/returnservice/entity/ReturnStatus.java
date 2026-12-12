package com.phcanh.returnservice.entity;

/** PENDING -> RECEIVED -> APPROVED; PENDING/RECEIVED -> REJECTED; PENDING -> CANCELLED. */
public enum ReturnStatus {
    PENDING, RECEIVED, APPROVED, REJECTED, CANCELLED
}
