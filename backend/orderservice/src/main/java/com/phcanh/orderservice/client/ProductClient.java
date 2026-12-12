package com.phcanh.orderservice.client;

import com.phcanh.orderservice.dto.VariantResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collection;
import java.util.List;

/**
 * Gọi API của Product Service bằng RestClient (đồng bộ: chờ kết quả rồi mới chạy tiếp).
 * Lỗi 4xx/5xx và lỗi kết nối được ném ra, GlobalExceptionHandler chuyển thành HTTP Status phù hợp.
 */
@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder,
                         @Value("${services.product.url}") String url) {
        this.restClient = builder
                .baseUrl(url)
                .build();
    }

    // Lấy nhiều biến thể trong 1 lần gọi; thiếu id nào thì Product trả 404
    public List<VariantResponse> getVariants(Collection<Long> variantIds) {
        return restClient.get()
                .uri(b -> b.path("/api/variants").queryParam("ids", variantIds.toArray()).build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    // Endpoint test của Lab 03 (GET /api/orders/variant/{id})
    public VariantResponse getVariant(Long variantId) {
        return restClient.get()
                .uri("/api/variants/{id}", variantId)
                .retrieve()
                .body(VariantResponse.class);
    }
}
