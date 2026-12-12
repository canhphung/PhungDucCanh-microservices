package com.phcanh.customerservice.entity;

/** ACTIVE được đăng nhập, đặt hàng; LOCKED bị Admin khóa (không đăng nhập, Order từ chối đặt đơn) */
public enum CustomerStatus {
    ACTIVE, LOCKED
}
