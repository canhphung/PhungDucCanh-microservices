package com.phcanh.paymentservice.service;

import com.phcanh.paymentservice.dto.RefundRequest;
import com.phcanh.paymentservice.dto.RefundResponse;
import com.phcanh.paymentservice.entity.Payment;
import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.PaymentStatus;
import com.phcanh.paymentservice.entity.Refund;
import com.phcanh.paymentservice.entity.RefundSource;
import com.phcanh.paymentservice.entity.RefundStatus;
import com.phcanh.paymentservice.exception.BadRequestException;
import com.phcanh.paymentservice.exception.ConflictException;
import com.phcanh.paymentservice.exception.ResourceNotFoundException;
import com.phcanh.paymentservice.repository.PaymentRepository;
import com.phcanh.paymentservice.repository.RefundRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Hoàn tiền: Order (hủy đơn đã trả) và Return (trả hàng) tạo yêu cầu, Admin xác nhận đã chuyển trả.
 * refunded_amount cộng ngay khi tạo để chặn hoàn vượt. Ví điện tử mô phỏng nên hoàn xong ngay.
 */
@Service
public class RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);
    private final RefundRepository repository;
    private final PaymentRepository paymentRepository;

    public RefundService(RefundRepository repository, PaymentRepository paymentRepository) {
        this.repository = repository;
        this.paymentRepository = paymentRepository;
    }

    public List<RefundResponse> search(Long orderId, Long customerId, RefundStatus status) {
        return repository.search(orderId, customerId, status).stream().map(RefundResponse::from).toList();
    }

    /** Idempotent: ORDER_CANCEL theo orderId trả lại refund cũ; RETURN theo returnRequestId => 409. */
    @Transactional
    public RefundResponse create(RefundRequest request) {
        if (request.source() == RefundSource.RETURN && request.returnRequestId() == null) {
            throw new BadRequestException("Thiếu mã yêu cầu trả hàng");
        }
        Optional<RefundResponse> existing = findExisting(request);
        if (existing.isPresent()) return existing.get();

        Payment payment = paymentRepository.lockPaidByOrderId(request.orderId()).stream().findFirst()
                .orElseThrow(() -> new BadRequestException("Đơn hàng chưa được thanh toán, không cần hoàn tiền"));
        return RefundResponse.from(add(payment, request.source(), request.returnRequestId(), request.amount(), request.reason()));
    }

    /** Kiểm tra trùng trước khi kiểm tra số tiền (Order gọi hủy lại sau lỗi giữa chừng vẫn đi tiếp được). */
    public Optional<RefundResponse> findExisting(RefundRequest request) {
        if (request.source() == RefundSource.ORDER_CANCEL) {
            return repository.findByOrderIdAndSource(request.orderId(), RefundSource.ORDER_CANCEL).map(RefundResponse::from);
        }
        if (request.returnRequestId() != null
                && repository.existsByReturnRequestIdAndSource(request.returnRequestId(), RefundSource.RETURN)) {
            throw new ConflictException("Yêu cầu trả hàng này đã được hoàn tiền");
        }
        return Optional.empty();
    }

    /** Tạo refund cho payment ĐÃ KHÓA (gọi trong transaction của bên gọi). */
    Refund add(Payment payment, RefundSource source, Long returnRequestId, BigDecimal amount, String reason) {
        if (payment.getRefundedAmount().add(amount).compareTo(payment.getAmount()) > 0) {
            throw new BadRequestException("Số tiền hoàn vượt quá số tiền đã thanh toán");
        }
        Refund r = new Refund();
        r.setPayment(payment);
        r.setOrderId(payment.getOrderId());
        r.setReturnRequestId(source == RefundSource.RETURN ? returnRequestId : null);
        r.setSource(source);
        r.setAmount(amount);
        r.setReason(reason);
        if (payment.getMethod() == PaymentMethod.E_WALLET) { // mô phỏng: tiền về ví khách ngay
            r.setStatus(RefundStatus.COMPLETED);
            r.setCompletedAt(LocalDateTime.now());
        }
        repository.saveAndFlush(r);
        payment.setRefundedAmount(payment.getRefundedAmount().add(amount));
        markRefundedIfDone(payment);
        log.info("Tạo hoàn tiền id={} paymentId={} orderId={} source={} status={}",
                r.getId(), payment.getId(), payment.getOrderId(), source, r.getStatus());
        return r;
    }

    @Transactional
    public RefundResponse complete(Long id) {
        Refund r = repository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu hoàn tiền id = " + id));
        if (r.getStatus() == RefundStatus.PENDING) {
            Payment payment = paymentRepository.lockById(r.getPayment().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
            r.setStatus(RefundStatus.COMPLETED);
            r.setCompletedAt(LocalDateTime.now());
            repository.flush();
            markRefundedIfDone(payment);
            log.info("Hoàn tiền xong id={} paymentId={} paymentStatus={}", id, payment.getId(), payment.getStatus());
        }
        return RefundResponse.from(r);
    }

    // PAID -> REFUNDED khi đã hoàn đủ tiền và mọi refund đều đã chuyển xong
    private void markRefundedIfDone(Payment payment) {
        if (payment.getStatus() == PaymentStatus.PAID
                && payment.getRefundedAmount().compareTo(payment.getAmount()) == 0
                && !repository.existsByPaymentIdAndStatus(payment.getId(), RefundStatus.PENDING)) {
            payment.setStatus(PaymentStatus.REFUNDED);
        }
    }
}
