package com.phcanh.orderservice.client;

import com.phcanh.orderservice.exception.BadGatewayException;
import org.springframework.beans.factory.annotation.Value;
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

    // GET /api/payments trả PageResponse, chỉ cần content
    private record PaymentPage(List<Payment> content) {}

    private record RefundRequest(Long orderId, String source, Long returnRequestId, BigDecimal amount, String reason) {}

    private final RestClient restClient;

    public PaymentClient(RestClient.Builder builder, @Value("${services.payment.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public List<Payment> findByOrder(Long orderId) {
        // Mỗi đơn chỉ vài giao dịch, size=100 đủ lấy hết trong 1 trang
        PaymentPage page = restClient.get()
                .uri(b -> b.path("/api/payments").queryParam("orderId", orderId).queryParam("size", 100).build())
                .retrieve().body(PaymentPage.class);
        if (page == null || page.content() == null) throw new BadGatewayException("Payment Service trả về dữ liệu rỗng");
        return page.content();
    }

    public Payment create(Long orderId, Long customerId) {
        Payment payment = restClient.post().uri("/api/payments")
                .body(Map.of("orderId", orderId, "customerId", customerId))
                .retrieve().body(Payment.class);
        // Phản hồi rỗng => 502, đơn giữ nguyên trạng thái để Admin thử lại
        if (payment == null) throw new BadGatewayException("Payment Service trả về dữ liệu rỗng");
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
