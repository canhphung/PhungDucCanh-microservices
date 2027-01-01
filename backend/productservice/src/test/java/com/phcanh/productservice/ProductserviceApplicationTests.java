package com.phcanh.productservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Tắt Eureka: test không được đăng ký (rồi hủy đăng ký) đè lên service đang chạy thật
@SpringBootTest(properties = "eureka.client.enabled=false")
class ProductserviceApplicationTests {

	@Test
	void contextLoads() {
	}

}
