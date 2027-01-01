package com.phcanh.productservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cho biết instance nào đang trả lời, dùng để kiểm tra Load Balancing (Lab 06). */
@RestController
@RequestMapping("/api/products")
public class InstanceController {

    @Value("${server.port}")
    private String port;

    @GetMapping("/instance")
    public String getInstance() {
        return "Product Service - Port: " + port;
    }
}
