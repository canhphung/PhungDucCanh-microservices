package com.phcanh.inventoryservice.config;

import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

/**
 * Timeout 3s cho mọi RestClient (ProductClient, CustomerClient...): Service phụ thuộc treo
 * thì báo 503 ngay (ResourceAccessException) thay vì giữ request đặt hàng chờ mãi.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClientCustomizer timeoutCustomizer() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        return builder -> builder.requestFactory(factory);
    }
}
