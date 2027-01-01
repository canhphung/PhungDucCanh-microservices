package com.phcanh.inventoryservice.config;

import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.ConnectException;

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

    /**
     * @LoadBalanced: host trong URL là tên Service (http://product-service), LoadBalancer lấy danh sách instance
     * từ Eureka và chọn lần lượt. Prototype như builder mặc định của Spring Boot: mỗi Client có builder riêng.
     * configurer giữ lại timeout ở trên. Không còn instance nào thì LoadBalancer ném IllegalStateException,
     * đổi thành lỗi kết nối để vẫn ra ResourceAccessException => 503 như khi Service tắt.
     */
    @Bean
    @LoadBalanced
    @Scope("prototype")
    public RestClient.Builder restClientBuilder(RestClientBuilderConfigurer configurer) {
        return configurer.configure(RestClient.builder())
                .requestInterceptor((request, body, execution) -> {
                    try {
                        return execution.execute(request, body);
                    } catch (IllegalStateException e) {
                        throw new ConnectException(e.getMessage());
                    }
                });
    }
}
