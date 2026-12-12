package com.phcanh.returnservice.client;

import com.phcanh.returnservice.dto.OrderSummary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Gọi Order Service: đọc đơn, báo số lượng đã trả (idempotent theo returnRequestId). */
@Component
public class OrderClient {

    public record Line(Long orderItemId, Integer quantity) {}

    private record OrderReturnRequest(Long returnRequestId, List<Line> items) {}

    private final RestClient restClient;

    public OrderClient(RestClient.Builder builder, @Value("${services.order.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public OrderSummary get(Long orderId) {
        return restClient.get().uri("/api/orders/{id}", orderId).retrieve().body(OrderSummary.class);
    }

    public void returns(Long orderId, Long returnRequestId, List<Line> items) {
        restClient.post().uri("/api/orders/{id}/returns", orderId)
                .body(new OrderReturnRequest(returnRequestId, items)).retrieve().toBodilessEntity();
    }
}
