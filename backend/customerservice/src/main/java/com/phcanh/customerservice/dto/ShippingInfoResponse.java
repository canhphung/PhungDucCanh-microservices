package com.phcanh.customerservice.dto;

import com.phcanh.customerservice.entity.CustomerStatus;

/**
 * Nội bộ cho Order Service khi đặt hàng: Order tự kiểm tra status (LOCKED thì từ chối)
 * rồi chụp receiverName, receiverPhone, fullAddress vào đơn.
 */
public record ShippingInfoResponse(
        Long customerId,
        String fullName,
        String email,
        CustomerStatus status,
        Long addressId,
        String receiverName,
        String receiverPhone,
        String fullAddress
) {}
