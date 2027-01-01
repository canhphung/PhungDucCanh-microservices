package com.phcanh.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.config.server.environment.EnvironmentRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ConfigServerApplicationTests {

    @Autowired
    EnvironmentRepository repository;

    // Service nhận cả file riêng và file dùng chung, file riêng được ưu tiên (đứng trước)
    @Test
    void servesOwnAndSharedConfig() {
        List<?> own = repository.findOne("product-service", "default", null).getPropertySources().stream()
                .map(s -> s.getSource()).toList();
        assertEquals(2, own.size());
        assertTrue(own.get(0).toString().contains("app.message"));
        assertTrue(own.get(1).toString().contains("eureka.client.service-url.defaultZone"));
    }
}
