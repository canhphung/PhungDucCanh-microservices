package com.phcanh.orderservice.client;

import com.phcanh.orderservice.dto.VariantResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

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

    // Khách mua theo biến thể size/màu nên Order lấy thông tin và giá của biến thể
    public VariantResponse getVariant(Long variantId) {
        return restClient.get()
                .uri("/api/variants/{id}", variantId)
                .retrieve()
                .body(VariantResponse.class);
    }
}
