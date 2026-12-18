package com.phcanh.orderservice.client;

import com.phcanh.orderservice.dto.ShippingInfoResponse;
import com.phcanh.orderservice.exception.BadGatewayException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/** Gọi Customer Service: kiểm tra khách và lấy địa chỉ giao hàng khi đặt hàng. */
@Component
public class CustomerClient {

    private final RestClient restClient;

    public CustomerClient(RestClient.Builder builder,
                          @Value("${services.customer.url}") String url) {
        this.restClient = builder
                .baseUrl(url)
                .build();
    }

    // addressId null = địa chỉ mặc định của khách
    public ShippingInfoResponse getShippingInfo(Long customerId, Long addressId) {
        ShippingInfoResponse info = restClient.get()
                .uri(b -> b.path("/api/customers/{id}/shipping-info")
                        .queryParamIfPresent("addressId", Optional.ofNullable(addressId))
                        .build(customerId))
                .retrieve()
                .body(ShippingInfoResponse.class);
        if (info == null) throw new BadGatewayException("Customer Service trả về dữ liệu rỗng");
        return info;
    }
}
