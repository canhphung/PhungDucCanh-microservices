package com.phcanh.orderservice.controller;

import com.phcanh.orderservice.dto.EmailMessage;
import com.phcanh.orderservice.messaging.EmailProducer;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lab 04: so sánh thời gian phản hồi khi gửi Email đồng bộ / bất đồng bộ. Không đụng tới đơn hàng thật. */
@RestController
@RequestMapping("/api/demo")
public class AsyncDemoController {

    private static final Logger log = LoggerFactory.getLogger(AsyncDemoController.class);

    private final EmailProducer emailProducer;

    public AsyncDemoController(EmailProducer emailProducer) {
        this.emailProducer = emailProducer;
    }

    @PostMapping("/order")
    public String createOrder(@Valid @RequestBody EmailMessage request) throws InterruptedException {
        log.info("Bắt đầu đặt hàng");
        log.info("Request Thread: {}", Thread.currentThread().getName());
        Thread.sleep(1000); // mô phỏng xử lý đơn hàng
        log.info("Lưu đơn hàng thành công");
        // emailService.sendEmail(); // comment không được xóa
        // emailProducer.sendMessage("Gửi Email xác nhận đơn hàng"); // bản String, comment không được xóa
        emailProducer.sendMessage(request);
        log.info("Trả Response cho Client");
        return "Đặt hàng thành công";
    }
}
