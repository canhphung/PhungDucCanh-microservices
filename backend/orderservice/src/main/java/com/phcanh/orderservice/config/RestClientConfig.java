package com.phcanh.orderservice.config;

import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.ConnectException;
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
