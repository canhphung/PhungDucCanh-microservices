package com.phcanh.orderservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Gọi Inventory Service: giữ hàng khi đặt đơn, xuất kho khi giao, trả lại kho khi hủy.
 * referenceType luôn là ORDER, referenceId = orderId. Các API bên kia đều idempotent nên gọi lại an toàn.
 */
@Component
public class InventoryClient {

    public record Line(Long variantId, Integer quantity) {}

    private record ReservationRequest(String referenceType, Long referenceId, List<Line> items) {}

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder, @Value("${services.inventory.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    // Không đủ hàng => 409 "Size 41 màu Trắng chỉ còn 2 đôi", GlobalExceptionHandler chuyển tiếp nguyên văn
    public void reserve(Long orderId, List<Line> items) {
        restClient.post().uri("/api/reservations")
                .body(new ReservationRequest("ORDER", orderId, items))
                .retrieve().toBodilessEntity();
    }

    /** Xuất kho phần đang giữ. Trả false nếu đơn chưa từng giữ hàng (đơn tạo trước khi có Inventory). */
    public boolean commit(Long orderId) {
        try {
            restClient.post().uri("/api/reservations/ORDER/{id}/commit", orderId).retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound noReservation) {
            return false;
        }
    }

    /** Trả lại kho. 404 (chưa từng giữ hàng) coi như đã trả xong. */
    public void release(Long orderId) {
        try {
            restClient.post().uri("/api/reservations/ORDER/{id}/release", orderId).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound noReservation) {
            // không có gì để trả
        }
    }
}
