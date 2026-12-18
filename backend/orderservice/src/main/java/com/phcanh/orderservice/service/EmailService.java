package com.phcanh.orderservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Lab 04 câu A: mô phỏng gửi Email xác nhận (5 giây), không gửi thật. */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    // @Async // không cần nữa: RabbitMQ Listener đã xử lý Message trên luồng riêng (comment không được xóa)
    public void sendEmail() throws InterruptedException {
        log.info("Bắt đầu gởi mail");
        log.info("Email Thread: {}", Thread.currentThread().getName());
        Thread.sleep(5000);
        log.info("Gửi Email thành công");
    }
}
