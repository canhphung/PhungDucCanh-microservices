package com.phcanh.productservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Kiểm tra Load Balancing (instance nào đang trả lời) và Config Server (Lab 06). */
@RestController
@RequestMapping("/api/products")
public class InstanceController {

    @Value("${server.port}")
    private String port;

    @Value("${app.message}")   // config-repo/product-service.properties
    private String message;

    @GetMapping("/instance")
    public String getInstance() {
        return "Product Service - Port: " + port;
    }

    @GetMapping("/message")
    public String getMessage() {
        return message;
    }
}
