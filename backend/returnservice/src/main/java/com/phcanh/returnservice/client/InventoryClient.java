package com.phcanh.returnservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Gọi Inventory Service với referenceType = RETURN, referenceId = returnRequestId.
 * Các API bên kia đều idempotent theo cặp reference nên gọi lại an toàn.
 */
@Component
public class InventoryClient {

    private static final Logger log = LoggerFactory.getLogger(InventoryClient.class);

    public record Line(Long variantId, Integer quantity) {}

    private record ReservationRequest(String referenceType, Long referenceId, List<Line> items) {}

    private record StockImportRequest(List<Line> items, String note, String referenceType, Long referenceId) {}

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder, @Value("${services.inventory.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    // Không đủ hàng => 409
    public void reserve(Long returnRequestId, List<Line> items) {
        restClient.post().uri("/api/reservations")
                .body(new ReservationRequest("RETURN", returnRequestId, items))
                .retrieve().toBodilessEntity();
    }

    public void commit(Long returnRequestId) {
        restClient.post().uri("/api/reservations/RETURN/{id}/commit", returnRequestId).retrieve().toBodilessEntity();
    }

    /** Trả lại kho. 404 (chưa từng giữ hàng) coi như đã trả xong. */
    public void release(Long returnRequestId) {
        try {
            restClient.post().uri("/api/reservations/RETURN/{id}/release", returnRequestId).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound noReservation) {
            // không có gì để trả
            log.debug("Không có hàng giữ để trả cho RETURN {}", returnRequestId);
        }
    }

    /** Nhập lại hàng khách gửi về trong MỘT lệnh để Inventory chống nhập trùng theo (RETURN, id). */
    public void importReturned(Long returnRequestId, List<Line> items) {
        restClient.post().uri("/api/stocks/import")
                .body(new StockImportRequest(items, "Nhập hàng hoàn, yêu cầu đổi/trả " + returnRequestId,
                        "RETURN", returnRequestId))
                .retrieve().toBodilessEntity();
    }
}
