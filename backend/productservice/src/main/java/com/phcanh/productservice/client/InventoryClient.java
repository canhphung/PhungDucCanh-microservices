package com.phcanh.productservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Gọi Inventory Service: biến thể đã có dòng tồn kho chưa. Dòng tồn kho chỉ được tạo khi nhập kho và chụp
 * tên/size/màu/SKU lúc đó, nên biến thể đã có dòng thì không được đổi size/màu/SKU hay xóa (chỉ ngừng bán).
 * Inventory tắt => ResourceAccessException => 503, không cho sửa/xóa.
 */
@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder, @Value("${services.inventory.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public boolean hasStock(Long variantId) {
        try {
            restClient.get().uri("/api/stocks/{id}", variantId).retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound none) {
            return false;
        }
    }

    public boolean hasStockForProduct(Long productId) {
        List<?> rows = restClient.get().uri(b -> b.path("/api/stocks").queryParam("productId", productId).build())
                .retrieve().body(List.class);
        return rows != null && !rows.isEmpty();
    }
}
