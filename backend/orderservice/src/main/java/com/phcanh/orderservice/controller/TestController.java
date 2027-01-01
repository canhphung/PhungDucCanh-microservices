package com.phcanh.orderservice.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/** Gọi Product qua tên Service để xem request được chia giữa các instance (Lab 06). */
@RestController
@RequestMapping("/api/test")
public class TestController {

    private final RestClient restClient;

    public TestController(RestClient.Builder builder) {   // builder @LoadBalanced trong RestClientConfig
        this.restClient = builder.build();
    }

    @GetMapping("/product")
    public String testProduct() {
        return restClient.get()
                .uri("http://product-service/api/products/instance")
                .retrieve()
                .body(String.class);
    }
}
