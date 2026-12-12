package com.phcanh.orderservice.config;

import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Timeout 3s cho mọi RestClient (ProductClient, CustomerClient...): Service phụ thuộc treo
 * thì báo 503 ngay (ResourceAccessException) thay vì giữ request đặt hàng chờ mãi.
 * Dùng HttpClient của JDK vì HttpURLConnection không gửi được PATCH (PaymentClient.confirm).
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClientCustomizer timeoutCustomizer() {
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(3));
        return builder -> builder.requestFactory(factory);
    }
}
