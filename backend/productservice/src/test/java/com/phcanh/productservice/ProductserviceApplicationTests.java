package com.phcanh.productservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Không cần Config Server. Tắt Eureka: test không được đăng ký (rồi hủy đăng ký) đè lên service đang chạy thật
@SpringBootTest(properties = {"eureka.client.enabled=false", "config.optional=optional:", "app.message=test"})
class ProductserviceApplicationTests {

	@Test
	void contextLoads() {
	}

}
