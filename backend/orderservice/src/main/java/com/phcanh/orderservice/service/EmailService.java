package com.phcanh.orderservice.service;

import org.springframework.stereotype.Service;

/** Lab 04 câu A: mô phỏng gửi Email xác nhận (5 giây), không gửi thật. */
@Service
public class EmailService {

    // @Async // không cần nữa: RabbitMQ Listener đã xử lý Message trên luồng riêng (comment không được xóa)
    public void sendEmail() throws InterruptedException {
        System.out.println("Bắt đầu gởi mail");
        System.out.println("Email Thread: " + Thread.currentThread().getName());
        Thread.sleep(5000);
        System.out.println("Gửi Email thành công");
    }
}
