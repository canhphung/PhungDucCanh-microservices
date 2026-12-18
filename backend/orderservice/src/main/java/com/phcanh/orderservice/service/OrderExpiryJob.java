package com.phcanh.orderservice.service;

import com.phcanh.orderservice.dto.CancelOrderRequest;
import com.phcanh.orderservice.entity.PaymentMethod;
import com.phcanh.orderservice.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Mỗi phút hủy đơn online quá hạn thanh toán (ví 15 phút, chuyển khoản 24h kể từ lúc đặt), COD không hết hạn.
 * Order là nơi duy nhất hủy đơn quá hạn; Payment chỉ đổi giao dịch sang EXPIRED theo cùng mốc.
 */
@Component
public class OrderExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(OrderExpiryJob.class);

    private final OrderRepository repository;
    private final OrderService service;

    public OrderExpiryJob(OrderRepository repository, OrderService service) {
        this.repository = repository;
        this.service = service;
    }

    @Scheduled(fixedDelay = 60_000)
    public void cancelOverdue() {
        LocalDateTime now = LocalDateTime.now();
        var overdue = repository.findOverdue(PaymentMethod.E_WALLET, now.minusMinutes(15), PaymentMethod.BANK_TRANSFER, now.minusHours(24));
        for (Long id : overdue) {
            try {
                // Hủy như Admin (customerId null): trả hàng về kho, trả lượt mã. Đơn vừa thanh toán xong thì cancel thấy CONFIRMED và bỏ qua
                service.cancelIfPending(id, new CancelOrderRequest(null, "Hết hạn thanh toán"));
            } catch (RuntimeException e) {
                log.warn("Chưa hủy được đơn quá hạn #{}: {}", id, e.getMessage()); // phút sau thử lại
            }
        }
    }

    /** Lab 05 C.4: nhắc khách thanh toán trước khi hết hạn (ví sau 10 phút, chuyển khoản sau 20h), mỗi đơn nhắc 1 lần. */
    @Scheduled(fixedDelay = 60_000)
    public void remindPayment() {
        LocalDateTime now = LocalDateTime.now();
        var due = repository.findPaymentReminderDue(PaymentMethod.E_WALLET, now.minusMinutes(10), PaymentMethod.BANK_TRANSFER, now.minusHours(20));
        for (Long id : due) {
            try {
                service.remindPaymentIfDue(id);
            } catch (RuntimeException e) {
                log.warn("Chưa nhắc thanh toán được đơn #{}: {}", id, e.getMessage()); // cờ vẫn null, phút sau thử lại
            }
        }
    }
}
