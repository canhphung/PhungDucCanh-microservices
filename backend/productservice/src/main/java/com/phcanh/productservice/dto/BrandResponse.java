package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.Brand;

public record BrandResponse(Long id, String name, String description) {

    public static BrandResponse from(Brand e) {
        return new BrandResponse(e.getId(), e.getName(), e.getDescription());
    }
}
