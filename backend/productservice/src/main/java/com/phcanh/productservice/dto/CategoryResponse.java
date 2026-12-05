package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.Category;

public record CategoryResponse(Long id, String name, String description) {

    public static CategoryResponse from(Category e) {
        return new CategoryResponse(e.getId(), e.getName(), e.getDescription());
    }
}
