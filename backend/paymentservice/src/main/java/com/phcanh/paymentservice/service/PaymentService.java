package com.phcanh.paymentservice.service;

import com.phcanh.paymentservice.client.OrderClient;
import com.phcanh.paymentservice.dto.OrderSummary;
import com.phcanh.paymentservice.dto.PaymentRequest;
import com.phcanh.paymentservice.dto.PaymentResponse;
import com.phcanh.paymentservice.dto.PaymentStatsResponse;
import com.phcanh.paymentservice.dto.RefundResponse;
import com.phcanh.paymentservice.entity.Payment;
import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.PaymentStatus;
import com.phcanh.paymentservice.entity.Refund;
import com.phcanh.paymentservice.entity.RefundSource;
import com.phcanh.paymentservice.exception.ResourceNotFoundException;
import com.phcanh.paymentservice.repository.PaymentRepository;
import com.phcanh.paymentservice.repository.RefundRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Giao dịch thanh toán. Quy tắc "gọi Order trước, lưu DB sau": lời gọi HTTP nằm NGOÀI transaction,
 * chỉ khóa dòng payment trong các đoạn lưu ngắn (tx.execute). Nhờ vậy Payment không giữ khóa
 * trong lúc chờ Order, còn Order (đang khóa đơn khi hủy) gọi sang tạo refund cũng không bị kẹt.
 */
@Service
public class PaymentService {

    private static final EnumSet<PaymentStatus> ACTIVE = EnumSet.of(PaymentStatus.PENDING, PaymentStatus.PAID);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PaymentRepository repository;
    private final RefundRepository refundRepository;
    private final RefundService refundService;
    private final OrderClient orderClient;
    private final TransactionTemplate tx;

    public PaymentService(PaymentRepository repository, RefundRepository refundRepository, RefundService refundService,
                          OrderClient orderClient, TransactionTemplate tx) {
        this.repository = repository;
        this.refundRepository = refundRepository;
        this.refundService = refundService;
        this.orderClient = orderClient;
        this.tx = tx;
    }

    public List<PaymentResponse> search(Long orderId, Long customerId, PaymentStatus status, PaymentMethod method) {
        List<Payment> payments = repository.search(orderId, customerId, status, method);
        if (payments.isEmpty()) return List.of();
        Map<Long, List<RefundResponse>> refunds = refundRepository
                .findByPaymentIds(payments.stream().map(Payment::getId).toList()).stream()
                .map(RefundResponse::from).collect(Collectors.groupingBy(RefundResponse::paymentId));
        return payments.stream().map(p -> PaymentResponse.from(p, refunds.getOrDefault(p.getId(), List.of()))).toList();
    }

    /** customerId != null (Client) mà không phải chủ giao dịch => 404, không tiết lộ giao dịch tồn tại. */
    public PaymentResponse getById(Long id, Long customerId) {
        return toResponse(find(id, customerId));
    }

    /** Tạo giao dịch cho đơn PENDING (COD: cả SHIPPING); số tiền và phương thức chụp từ đơn. */
    public PaymentResponse create(PaymentRequest request) {
        OrderSummary order = orderClient.get(request.orderId());
        if (!request.customerId().equals(order.customerId())) {
            throw new IllegalArgumentException("Đơn hàng không thuộc khách hàng này");
        }
        // Đơn tạo trước khi có Payment không có phương thức => coi như COD (giống bên Order)
        PaymentMethod method = order.paymentMethod() != null ? order.paymentMethod() : PaymentMethod.COD;
        // COD khách chưa tạo giao dịch: Order tạo lúc giao xong (đơn SHIPPING) để đơn hoàn thành nào cũng có
        // khoản thu PAID, Return mới hoàn tiền được
        boolean codDelivering = method == PaymentMethod.COD && "SHIPPING".equals(order.status());
        if (!"PENDING".equals(order.status()) && !codDelivering) {
            throw new IllegalArgumentException("Đơn hàng không còn ở trạng thái chờ thanh toán");
        }
        if (order.totalAmount() == null || order.totalAmount().signum() <= 0) {
            throw new IllegalArgumentException("Đơn hàng không cần thanh toán");
        }
        LocalDateTime expiresAt = switch (method) {
            case COD -> null;
            case BANK_TRANSFER -> order.createdAt().plusHours(24);
            case E_WALLET -> order.createdAt().plusMinutes(15);
        };
        if (expiresAt != null && expiresAt.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Đơn hàng đã quá hạn thanh toán");
        }
        if (repository.existsByOrderIdAndStatusIn(order.id(), ACTIVE)) {
            throw new IllegalStateException("Đơn hàng đã có giao dịch thanh toán");
        }
        try {
            return tx.execute(s -> {
                Payment p = new Payment();
                p.setOrderId(order.id());
                p.setCustomerId(order.customerId());
                p.setMethod(method);
                p.setAmount(order.totalAmount());
                p.setExpiresAt(expiresAt);
                // Mã thật cần id: lưu với mã tạm (cột NOT NULL, Hibernate có thể insert ngay) rồi đổi trong cùng transaction
                p.setTransactionCode("TMP" + UUID.randomUUID().toString().substring(0, 24));
                repository.saveAndFlush(p);
                p.setTransactionCode("PAY" + LocalDate.now().format(DAY) + p.getId());
                return PaymentResponse.from(p, List.of());
            });
        } catch (DataIntegrityViolationException duplicate) {
            // 2 request tạo cùng lúc: partial unique index ux_payment_active chặn request sau
            throw new IllegalStateException("Đơn hàng đã có giao dịch thanh toán");
        }
    }

    /**
     * Xác nhận đã nhận tiền.
     * COD: Order gọi khi đơn giao xong (COMPLETED), chỉ đổi PAID.
     * BANK_TRANSFER: Admin xác nhận, báo Order /paid trước rồi mới lưu PAID. Đơn đã bị hủy (tiền về muộn)
     * thì vẫn PAID và tự tạo yêu cầu hoàn tiền.
     */
    public PaymentResponse confirm(Long id, String note) {
        Payment p = find(id, null);
        switch (p.getMethod()) {
            case E_WALLET -> throw new IllegalArgumentException("Giao dịch ví điện tử không xác nhận thủ công");
            case COD -> {
                return save(s -> {
                    Payment locked = lock(id);
                    if (locked.getStatus() == PaymentStatus.PAID) return locked;
                    requireStatus(locked, PaymentStatus.PENDING);
                    markPaid(locked, note);
                    return locked;
                });
            }
            default -> { }
        }
        if (p.getStatus() == PaymentStatus.PAID) {
            // Idempotent: lần trước đã lưu PAID nhưng có thể Order chưa nhận /paid
            OrderSummary order = orderClient.get(p.getOrderId());
            if ("PENDING".equals(order.status())) orderClient.paid(p.getOrderId(), p.getId(), p.getAmount());
            return toResponse(p);
        }
        requireStatus(p, PaymentStatus.PENDING, PaymentStatus.EXPIRED); // EXPIRED: chuyển khoản về muộn
        boolean orderCancelled = false;
        try {
            orderClient.paid(p.getOrderId(), p.getId(), p.getAmount());
        } catch (HttpClientErrorException.BadRequest notPending) {
            if (!"CANCELLED".equals(orderClient.get(p.getOrderId()).status())) throw notPending;
            orderCancelled = true;
        }
        boolean refund = orderCancelled;
        return save(s -> {
            Payment locked = lock(id);
            if (locked.getStatus() == PaymentStatus.PAID) return locked; // request khác vừa xác nhận xong
            requireStatus(locked, PaymentStatus.PENDING, PaymentStatus.EXPIRED);
            markPaid(locked, note);
            if (refund && refundRepository.findByOrderIdAndSource(locked.getOrderId(), RefundSource.ORDER_CANCEL).isEmpty()) {
                refundService.add(locked, RefundSource.ORDER_CANCEL, null, locked.getAmount(),
                        "Đơn đã hủy trước khi xác nhận chuyển khoản");
            }
            return locked;
        });
    }

    /** Trang ví mô phỏng trả kết quả. Thành công: báo Order /paid. Thất bại: yêu cầu Order hủy đơn. */
    public PaymentResponse simulate(Long id, Long customerId, boolean success) {
        Payment p = find(id, customerId);
        if (p.getMethod() != PaymentMethod.E_WALLET) {
            throw new IllegalArgumentException("Chỉ giao dịch ví điện tử mới dùng mô phỏng");
        }
        if (success && p.getStatus() == PaymentStatus.PAID) return toResponse(p); // bấm 2 lần
        boolean expired = p.getStatus() == PaymentStatus.EXPIRED
                || (p.getStatus() == PaymentStatus.PENDING && p.getExpiresAt().isBefore(LocalDateTime.now()));
        // Order đã nhận /paid ngay trước hạn nhưng Payment chưa kịp lưu (timeout, job hết hạn chen giữa): ghi PAID theo Order
        if (success && expired && paidOnOrder(p)) return finish(id, PaymentStatus.PAID);
        requireStatus(p, PaymentStatus.PENDING);
        if (expired) throw new IllegalArgumentException("Giao dịch đã hết hạn");

        PaymentStatus result;
        if (success) {
            try {
                orderClient.paid(p.getOrderId(), p.getId(), p.getAmount());
                result = PaymentStatus.PAID;
            } catch (HttpClientErrorException.BadRequest notPending) {
                if (!"CANCELLED".equals(orderClient.get(p.getOrderId()).status())) throw notPending;
                result = PaymentStatus.CANCELLED; // đơn đã hủy, tiền chưa trừ
            }
        } else if (paidOnOrder(p)) {
            // Lần bấm "thành công" trước đã tới Order (rồi timeout): không hủy đơn đã trả tiền
            result = PaymentStatus.PAID;
        } else {
            try {
                orderClient.cancel(p.getOrderId(), "Thanh toán thất bại");
                result = PaymentStatus.FAILED;
            } catch (HttpClientErrorException.BadRequest notCancelled) {
                // 400: đơn đã kết thúc, hoặc vừa nhận /paid (refund từ chối vì giao dịch chưa PAID)
                result = paidOnOrder(p) ? PaymentStatus.PAID : PaymentStatus.FAILED;
            }
        }
        return finish(id, result);
    }

    /** Mỗi đơn chỉ có 1 giao dịch đang chờ và không tạo mới được sau hạn, nên đơn có paidAt nghĩa là đã trả qua giao dịch này. */
    private boolean paidOnOrder(Payment p) {
        return orderClient.get(p.getOrderId()).paidAt() != null;
    }

    private PaymentResponse finish(Long id, PaymentStatus result) {
        return save(s -> {
            Payment locked = lock(id);
            if (result == PaymentStatus.PAID) {
                // Order đã ghi nhận tiền: giao dịch phải theo, kể cả khi job vừa đổi sang EXPIRED
                if (locked.getStatus() == PaymentStatus.PENDING || locked.getStatus() == PaymentStatus.EXPIRED) markPaid(locked, null);
            } else if (locked.getStatus() == PaymentStatus.PENDING) {
                locked.setStatus(result);
            }
            return locked;
        });
    }

    /** Mỗi phút: giao dịch online quá hạn => EXPIRED. Không gọi Order, Order tự hủy đơn theo cùng mốc. */
    @Scheduled(fixedDelay = 60_000)
    public void expireOverdue() {
        tx.executeWithoutResult(s -> repository.expireOverdue(LocalDateTime.now()));
    }

    /** Lọc theo ngày: from <= thời điểm < to + 1 ngày. Đủ 3 phương thức, kể cả khi chưa có giao dịch. */
    public List<PaymentStatsResponse> stats(LocalDate from, LocalDate to) {
        // Không lọc thì dùng mốc rất xa: Postgres không đoán được kiểu của tham số null trong "? is null"
        LocalDateTime start = from != null ? from.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0);
        LocalDateTime end = to != null ? to.plusDays(1).atStartOfDay() : LocalDateTime.of(3000, 1, 1, 0, 0);
        Map<Object, Object[]> paid = repository.paidByMethod(start, end).stream().collect(Collectors.toMap(r -> r[0], r -> r));
        Map<Object, Object[]> refunded = refundRepository.refundedByMethod(start, end).stream().collect(Collectors.toMap(r -> r[0], r -> r));
        return Arrays.stream(PaymentMethod.values()).map(m -> {
            Object[] pr = paid.get(m), rr = refunded.get(m);
            return new PaymentStatsResponse(m, pr != null ? ((Number) pr[1]).longValue() : 0,
                    pr != null ? (BigDecimal) pr[2] : BigDecimal.ZERO, rr != null ? (BigDecimal) rr[1] : BigDecimal.ZERO);
        }).toList();
    }

    // ================== Hàm phụ ==================

    private Payment find(Long id, Long customerId) {
        return repository.findById(id)
                .filter(p -> customerId == null || customerId.equals(p.getCustomerId()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
    }

    private Payment lock(Long id) {
        return repository.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch"));
    }

    private PaymentResponse save(TransactionCallback<Payment> work) {
        return tx.execute(s -> toResponse(work.doInTransaction(s)));
    }

    private static void markPaid(Payment p, String note) {
        p.setStatus(PaymentStatus.PAID);
        p.setPaidAt(LocalDateTime.now());
        if (note != null && !note.isBlank()) p.setNote(note.trim());
    }

    private static void requireStatus(Payment p, PaymentStatus... allowed) {
        if (!Arrays.asList(allowed).contains(p.getStatus())) {
            throw new IllegalArgumentException("Giao dịch đã kết thúc, không thể cập nhật");
        }
    }

    private PaymentResponse toResponse(Payment p) {
        List<RefundResponse> refunds = refundRepository.findByPaymentIds(List.of(p.getId())).stream()
                .map(RefundResponse::from).toList();
        return PaymentResponse.from(p, refunds);
    }
}
