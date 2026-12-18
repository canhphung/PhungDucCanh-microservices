package com.phcanh.returnservice.client;

import com.phcanh.returnservice.dto.VariantSummary;
import com.phcanh.returnservice.exception.BadGatewayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Gọi Product Service: kiểm tra size mới khi đổi size. */
@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder, @Value("${services.product.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    public VariantSummary getVariant(Long variantId) {
        VariantSummary v = restClient.get().uri("/api/variants/{id}", variantId).retrieve().body(VariantSummary.class);
        if (v == null) throw new BadGatewayException("Product Service trả về dữ liệu rỗng");
        return v;
    }
}
