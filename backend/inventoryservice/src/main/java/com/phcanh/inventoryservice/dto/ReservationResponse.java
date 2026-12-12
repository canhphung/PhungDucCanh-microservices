package com.phcanh.inventoryservice.dto;

import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.entity.ReservationStatus;
import com.phcanh.inventoryservice.entity.StockReservation;

import java.util.List;

public record ReservationResponse(ReferenceType referenceType, Long referenceId, List<Line> items) {

    public record Line(Long variantId, Integer quantity, ReservationStatus status) {}

    public static ReservationResponse from(ReferenceType type, Long id, List<StockReservation> lines) {
        return new ReservationResponse(type, id, lines.stream()
                .map(r -> new Line(r.getVariantId(), r.getQuantity(), r.getStatus()))
                .toList());
    }
}
