package com.phcanh.orderservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/**
 * Gọi Payment Service: xác nhận đã thu tiền COD khi giao xong, tạo yêu cầu hoàn tiền khi hủy đơn đã trả.
 * Cả hai đều idempotent bên Payment nên gọi lại an toàn.
 */
@Component
public class PaymentClient {

    public record Payment(Long id, String method, String status, BigDecimal amount) {}

    private record RefundRequest(Long orderId, String source, Long returnRequestId, BigDecimal amount, String reason) {}

    private final RestClient restClient;

    public PaymentClient(RestClient.Builder builder, @Value("${services.payment.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public List<Payment> findPending(Long orderId) {
        return restClient.get()
                .uri(b -> b.path("/api/payments").queryParam("orderId", orderId).queryParam("status", "PENDING").build())
                .retrieve().body(new ParameterizedTypeReference<>() {});
    }

    public void confirm(Long paymentId) {
        restClient.patch().uri("/api/payments/{id}/confirm", paymentId).retrieve().toBodilessEntity();
    }

    // Đơn đã có refund ORDER_CANCEL thì Payment trả lại refund cũ
    public void refundCancelledOrder(Long orderId, BigDecimal amount, String reason) {
        restClient.post().uri("/api/refunds")
                .body(new RefundRequest(orderId, "ORDER_CANCEL", null, amount, reason))
                .retrieve().toBodilessEntity();
    }
}
