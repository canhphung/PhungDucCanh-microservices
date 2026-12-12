package com.phcanh.orderservice.client;

import com.phcanh.orderservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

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

    public List<Payment> findByOrder(Long orderId) {
        List<Payment> payments = restClient.get()
                .uri(b -> b.path("/api/payments").queryParam("orderId", orderId).build())
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return payments != null ? payments : List.of();
    }

    public Payment create(Long orderId, Long customerId) {
        Payment payment = restClient.post().uri("/api/payments")
                .body(Map.of("orderId", orderId, "customerId", customerId))
                .retrieve().body(Payment.class);
        // Phản hồi rỗng => 503, đơn giữ nguyên trạng thái để Admin thử lại
        if (payment == null) throw new ServiceUnavailableException("Payment Service không trả về giao dịch, vui lòng thử lại");
        return payment;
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
