package com.phcanh.inventoryservice.dto;

import com.phcanh.inventoryservice.entity.StockLevel;

public record AvailabilityResponse(Long variantId, Integer available, StockLevel level) {}
