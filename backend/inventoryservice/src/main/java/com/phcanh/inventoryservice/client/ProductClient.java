package com.phcanh.inventoryservice.client;

import com.phcanh.inventoryservice.dto.ProductVariantInfo;
import com.phcanh.inventoryservice.exception.BadGatewayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collection;
import java.util.List;

/** Gọi Product Service: lấy bản sao tên/size/màu/SKU khi nhập kho biến thể mới, và chép tồn kho cũ. */
@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder, @Value("${services.product.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    // Thiếu id nào thì Product trả 404 "Không tìm thấy biến thể id = x"
    public List<ProductVariantInfo> getVariants(Collection<Long> ids) {
        List<ProductVariantInfo> body = restClient.get()
                .uri(b -> b.path("/api/variants").queryParam("ids", ids.toArray()).build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return requireBody(body);
    }

    public List<ProductVariantInfo.Product> getProducts() {
        List<ProductVariantInfo.Product> body =
                restClient.get().uri("/api/products").retrieve().body(new ParameterizedTypeReference<>() {});
        return requireBody(body);
    }

    // Body rỗng là lỗi của Product (502), không coi là danh sách rỗng
    private static <T> T requireBody(T body) {
        if (body == null) throw new BadGatewayException("Product Service trả về dữ liệu rỗng");
        return body;
    }
}
