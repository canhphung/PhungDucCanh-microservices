package com.phcanh.orderservice.dto;

import com.phcanh.orderservice.entity.Cart;

import java.util.List;

public record CartResponse(Long id, Long customerId, List<Item> items) {

    public record Item(Long id, Long productId, Long variantId, Integer quantity) {}

    public static CartResponse from(Cart cart) {
        return new CartResponse(
                cart.getId(),
                cart.getCustomerId(),
                cart.getItems().stream()
                        .map(i -> new Item(i.getId(), i.getProductId(), i.getVariantId(), i.getQuantity()))
                        .toList());
    }
}
