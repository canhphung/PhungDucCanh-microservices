package com.phcanh.paymentservice.client;

import com.phcanh.paymentservice.dto.OrderSummary;
import com.phcanh.paymentservice.exception.BadGatewayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * Gọi Order Service: đọc đơn, báo đã thanh toán (/paid), yêu cầu hủy đơn khi ví mô phỏng thất bại.
 * Lỗi 4xx của Order được GlobalExceptionHandler chuyển tiếp nguyên message; Order tắt => 503.
 */
@Component
public class OrderClient {

    private record PaidRequest(Long paymentId, BigDecimal amount) {}

    private record CancelRequest(Long customerId, String reason) {}

    private final RestClient restClient;

    public OrderClient(RestClient.Builder builder, @Value("${services.order.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public OrderSummary get(Long orderId) {
        OrderSummary order = restClient.get().uri("/api/orders/{id}", orderId).retrieve().body(OrderSummary.class);
        if (order == null) throw new BadGatewayException("Order Service trả về dữ liệu rỗng");
        return order;
    }

    // Đơn không còn chờ thanh toán => 400 "Đơn hàng không còn chờ thanh toán"
    public void paid(Long orderId, Long paymentId, BigDecimal amount) {
        restClient.post().uri("/api/orders/{id}/paid", orderId)
                .body(new PaidRequest(paymentId, amount)).retrieve().toBodilessEntity();
    }

    // customerId = null: hệ thống hủy (Order trả hàng giữ về kho, trả lượt mã)
    public void cancel(Long orderId, String reason) {
        restClient.post().uri("/api/orders/{id}/cancel", orderId)
                .body(new CancelRequest(null, reason)).retrieve().toBodilessEntity();
    }
}
