package com.phcanh.customerservice.dto;

public record AddressResponse(
        Long id,
        String receiverName,
        String receiverPhone,
        String addressLine,
        String ward,
        String district,
        String province,
        boolean isDefault,
        String fullAddress
) {}
