package com.phcanh.returnservice.dto;

/** Bản rút gọn VariantResponse của Product Service. */
public record VariantSummary(Long id, Long productId, String size, String color, Boolean active, Boolean productActive) {}
