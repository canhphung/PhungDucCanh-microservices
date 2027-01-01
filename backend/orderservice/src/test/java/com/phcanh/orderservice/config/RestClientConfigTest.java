package com.phcanh.orderservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertThrows;

class RestClientConfigTest {

    // Không còn instance nào => phải là ResourceAccessException (503, và OrderService biết để trả hàng đã giữ)
    @Test
    void noInstanceBecomesConnectionError() {
        RestClient client = new RestClientConfig().restClientBuilder(new RestClientBuilderConfigurer())
                .requestInterceptor((request, body, execution) -> {   // đứng sau như interceptor của LoadBalancer
                    throw new IllegalStateException("No instances available for product-service");
                })
                .build();
        assertThrows(ResourceAccessException.class,
                () -> client.get().uri("http://product-service/x").retrieve().body(String.class));
    }
}
