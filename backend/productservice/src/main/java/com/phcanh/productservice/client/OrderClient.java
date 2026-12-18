package com.phcanh.productservice.client;

import com.phcanh.productservice.exception.BadGatewayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * Gọi API của Order Service. Lỗi 4xx/5xx và lỗi kết nối được ném ra,
 * GlobalExceptionHandler chuyển thành HTTP Status phù hợp (Order down => 503).
 */
@Component
public class OrderClient {

    public record PurchaseCheckResponse(boolean purchased) {}

    private final RestClient restClient;

    public OrderClient(RestClient.Builder builder,
                       @Value("${services.order.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    // Khách đã nhận (đơn COMPLETED) mẫu giày này chưa; variantId != null thì phải đúng biến thể đó
    public boolean hasPurchased(Long customerId, Long productId, Long variantId) {
        PurchaseCheckResponse res = restClient.get()
                .uri(b -> b.path("/api/orders/purchased")
                        .queryParam("customerId", customerId)
                        .queryParam("productId", productId)
                        .queryParamIfPresent("variantId", Optional.ofNullable(variantId))
                        .build())
                .retrieve()
                .body(PurchaseCheckResponse.class);
        if (res == null) throw new BadGatewayException("Order Service trả về dữ liệu rỗng");
        return res.purchased();
    }
}
