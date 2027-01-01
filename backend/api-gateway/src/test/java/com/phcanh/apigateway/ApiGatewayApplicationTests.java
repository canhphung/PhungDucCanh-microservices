package com.phcanh.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.reactive.server.WebTestClient;

// Tắt Eureka: không có instance nào, đủ để kiểm tra route, CORS và thông báo lỗi của Gateway
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"eureka.client.enabled=false", "config.optional=optional:"})
class ApiGatewayApplicationTests {

    @LocalServerPort
    int port;

    private WebTestClient client() {
        return WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void serviceDownReturns503WithMessage() {
        client().get().uri("/api/orders/1").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.message").isEqualTo("Dịch vụ tạm thời không hoạt động, vui lòng thử lại sau");
    }

    @Test
    void unknownPathReturns404WithMessage() {
        client().get().uri("/api/khong-co").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.message").isEqualTo("Không tìm thấy đường dẫn");
    }

    @Test
    void corsAllowsOnlyFrontend() {
        client().method(HttpMethod.OPTIONS).uri("/api/orders/1/status")
                .header("Origin", "http://localhost:5173").header("Access-Control-Request-Method", "PATCH").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5173");
        client().method(HttpMethod.OPTIONS).uri("/api/orders/1/status")
                .header("Origin", "http://evil.test").header("Access-Control-Request-Method", "PATCH").exchange()
                .expectStatus().isForbidden();
    }
}
