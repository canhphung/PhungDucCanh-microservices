package com.phcanh.orderservice.dto;

/** Dữ liệu nhận từ Customer Service (GET /api/customers/{id}/shipping-info). */
public record ShippingInfoResponse(
        Long customerId,
        String fullName,
        String email,
        String status,
        Long addressId,
        String receiverName,
        String receiverPhone,
        String fullAddress
) {}
