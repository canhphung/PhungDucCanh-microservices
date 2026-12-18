package com.phcanh.returnservice.client;

import com.phcanh.returnservice.dto.OrderSummary;
import com.phcanh.returnservice.exception.BadGatewayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/** Gọi Order Service: đọc đơn, báo số lượng đã trả (idempotent theo returnRequestId). */
@Component
public class OrderClient {

    public record Line(Long orderItemId, Integer quantity) {}

    private record OrderReturnRequest(Long returnRequestId, List<Line> items, BigDecimal refundAmount) {}

    private final RestClient restClient;

    public OrderClient(RestClient.Builder builder, @Value("${services.order.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public OrderSummary get(Long orderId) {
        OrderSummary order = restClient.get().uri("/api/orders/{id}", orderId).retrieve().body(OrderSummary.class);
        // items/totalAmount dùng để tính hoàn tiền, thiếu thì coi như Order trả rỗng
        if (order == null || order.items() == null || order.totalAmount() == null) {
            throw new BadGatewayException("Order Service trả về dữ liệu rỗng");
        }
        return order;
    }

    // refundAmount: Order trừ khỏi doanh thu của đơn
    public void returns(Long orderId, Long returnRequestId, List<Line> items, BigDecimal refundAmount) {
        restClient.post().uri("/api/orders/{id}/returns", orderId)
                .body(new OrderReturnRequest(returnRequestId, items, refundAmount)).retrieve().toBodilessEntity();
    }
}
