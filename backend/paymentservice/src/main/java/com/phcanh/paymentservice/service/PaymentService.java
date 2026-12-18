package com.phcanh.paymentservice.service;

import com.phcanh.paymentservice.client.OrderClient;
import com.phcanh.paymentservice.dto.OrderSummary;
import com.phcanh.paymentservice.dto.PageResponse;
import com.phcanh.paymentservice.dto.PaymentRequest;
import com.phcanh.paymentservice.dto.PaymentResponse;
import com.phcanh.paymentservice.dto.PaymentStatsResponse;
import com.phcanh.paymentservice.dto.RefundResponse;
import com.phcanh.paymentservice.entity.Payment;
import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.PaymentStatus;
import com.phcanh.paymentservice.entity.Refund;
import com.phcanh.paymentservice.entity.RefundSource;
import com.phcanh.paymentservice.exception.BadRequestException;
import com.phcanh.paymentservice.exception.ConflictException;
import com.phcanh.paymentservice.exception.ResourceNotFoundException;
import com.phcanh.paymentservice.repository.PaymentRepository;
import com.phcanh.paymentservice.repository.RefundRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
import java.util.Locale;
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

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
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

    /** Lọc theo ngày tạo: from <= createdAt < to + 1 ngày. q: tiền tố mã giao dịch, không phân biệt hoa thường. */
    public PageResponse<PaymentResponse> search(Long orderId, Long customerId, PaymentStatus status, PaymentMethod method,
                                                String q, LocalDate from, LocalDate to, int page, int size) {
        checkRange(from, to);
        String code = q == null ? "" : q.trim().toUpperCase(Locale.ROOT);
        Page<Payment> payments = repository.search(orderId, customerId, status, method, code, start(from), end(to),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        Map<Long, List<RefundResponse>> refunds = payments.isEmpty() ? Map.of() : refundRepository
                .findByPaymentIds(payments.getContent().stream().map(Payment::getId).toList()).stream()
                .map(RefundResponse::from).collect(Collectors.groupingBy(RefundResponse::paymentId));
        return PageResponse.of(payments.map(p -> PaymentResponse.from(p, refunds.getOrDefault(p.getId(), List.of()))));
    }

    /** customerId != null (Client) mà không phải chủ giao dịch => 404, không tiết lộ giao dịch tồn tại. */
    public PaymentResponse getById(Long id, Long customerId) {
        return toResponse(find(id, customerId));
    }

    /** Tạo giao dịch cho đơn online PENDING, hoặc đơn COD SHIPPING; số tiền và phương thức chụp từ đơn. */
    public PaymentResponse create(PaymentRequest request) {
        OrderSummary order = orderClient.get(request.orderId());
        if (!request.customerId().equals(order.customerId())) {
            // Giống find(): không tiết lộ đơn của người khác tồn tại
            throw new ResourceNotFoundException("Không tìm thấy đơn hàng");
        }
        // Đơn tạo trước khi có Payment không có phương thức => coi như COD (giống bên Order)
        PaymentMethod method = order.paymentMethod() != null ? order.paymentMethod() : PaymentMethod.COD;
        // COD: Order tạo lúc giao xong (đơn SHIPPING, không còn hủy được) để đơn hoàn thành nào cũng có khoản thu PAID,
        // Return mới hoàn tiền được. Không tạo lúc đặt hàng: đơn hủy sau đó sẽ để lại giao dịch PENDING mãi
        if (method == PaymentMethod.COD && !"SHIPPING".equals(order.status())) {
            throw new BadRequestException("Đơn thanh toán khi nhận hàng được ghi nhận thanh toán lúc giao hàng");
        }
        if (method != PaymentMethod.COD && !"PENDING".equals(order.status())) {
            throw new BadRequestException("Đơn hàng không còn ở trạng thái chờ thanh toán");
        }
        if (order.totalAmount() == null || order.totalAmount().signum() <= 0) {
            throw new BadRequestException("Đơn hàng không cần thanh toán");
        }
        LocalDateTime orderedAt = order.createdAt() != null ? order.createdAt() : LocalDateTime.now();
        LocalDateTime expiresAt = switch (method) {
            case COD -> null;
            case BANK_TRANSFER -> orderedAt.plusHours(24);
            case E_WALLET -> orderedAt.plusMinutes(15);
        };
        if (expiresAt != null && expiresAt.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Đơn hàng đã quá hạn thanh toán");
        }
        if (repository.existsByOrderIdAndStatusIn(order.id(), ACTIVE)) {
            throw new ConflictException("Đơn hàng đã có giao dịch thanh toán");
        }
        try {
            PaymentResponse created = tx.execute(s -> {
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
            log.info("Tạo giao dịch id={} orderId={} method={}", created.id(), order.id(), method);
            return created;
        } catch (DataIntegrityViolationException duplicate) {
            // 2 request tạo cùng lúc: partial unique index ux_payment_active chặn request sau
            log.warn("Tạo trùng giao dịch cho orderId={}", order.id());
            throw new ConflictException("Đơn hàng đã có giao dịch thanh toán");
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
            case E_WALLET -> throw new BadRequestException("Giao dịch ví điện tử không xác nhận thủ công");
            case COD -> {
                // Chỉ thu tiền khi đơn đang giao/đã giao; giao dịch COD cũ của đơn đã hủy không được thành PAID
                String orderStatus = orderClient.get(p.getOrderId()).status();
                if (p.getStatus() != PaymentStatus.PAID && !"SHIPPING".equals(orderStatus) && !"COMPLETED".equals(orderStatus)) {
                    throw new ConflictException("Đơn hàng chưa giao hoặc đã hủy, không thể xác nhận thu tiền");
                }
                return save(s -> {
                    Payment locked = lock(id);
                    if (locked.getStatus() == PaymentStatus.PAID) return locked;
                    requireStatus(locked, PaymentStatus.PENDING);
                    markPaid(locked, note);
                    log.info("Xác nhận thu COD paymentId={} orderId={}", id, locked.getOrderId());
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
        } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.Conflict notPending) {
            if (!"CANCELLED".equals(orderClient.get(p.getOrderId()).status())) throw notPending;
            orderCancelled = true;
            log.warn("Chuyển khoản về sau khi đơn đã hủy paymentId={} orderId={} => tạo hoàn tiền", id, p.getOrderId());
        } catch (HttpClientErrorException.NotFound deleted) {
            // Admin chỉ xóa được đơn đã hủy => tiền về muộn cho đơn đã xóa cũng ghi PAID và hoàn lại
            orderCancelled = true;
            log.warn("Chuyển khoản về sau khi đơn đã bị xóa paymentId={} orderId={} => tạo hoàn tiền", id, p.getOrderId());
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
            log.info("Xác nhận chuyển khoản paymentId={} orderId={}", id, locked.getOrderId());
            return locked;
        });
    }

    /** Trang ví mô phỏng trả kết quả. Thành công: báo Order /paid. Thất bại: yêu cầu Order hủy đơn. */
    public PaymentResponse simulate(Long id, Long customerId, boolean success) {
        Payment p = find(id, customerId);
        if (p.getMethod() != PaymentMethod.E_WALLET) {
            throw new BadRequestException("Chỉ giao dịch ví điện tử mới dùng mô phỏng");
        }
        if (success && p.getStatus() == PaymentStatus.PAID) return toResponse(p); // bấm 2 lần
        boolean expired = p.getStatus() == PaymentStatus.EXPIRED
                || (p.getStatus() == PaymentStatus.PENDING && p.getExpiresAt().isBefore(LocalDateTime.now()));
        // Order đã nhận /paid ngay trước hạn nhưng Payment chưa kịp lưu (timeout, job hết hạn chen giữa): ghi PAID theo Order
        if (success && expired && paidOnOrder(p)) return finish(id, PaymentStatus.PAID);
        requireStatus(p, PaymentStatus.PENDING);
        if (expired) throw new ConflictException("Giao dịch đã hết hạn");

        PaymentStatus result;
        if (success) {
            try {
                orderClient.paid(p.getOrderId(), p.getId(), p.getAmount());
                result = PaymentStatus.PAID;
            } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.Conflict notPending) {
                if (!"CANCELLED".equals(orderClient.get(p.getOrderId()).status())) throw notPending;
                log.warn("Order từ chối /paid vì đơn đã hủy paymentId={} orderId={}", id, p.getOrderId());
                result = PaymentStatus.CANCELLED; // đơn đã hủy, tiền chưa trừ
            }
        } else if (paidOnOrder(p)) {
            // Lần bấm "thành công" trước đã tới Order (rồi timeout): không hủy đơn đã trả tiền
            result = PaymentStatus.PAID;
        } else {
            try {
                orderClient.cancel(p.getOrderId(), "Thanh toán thất bại");
                result = PaymentStatus.FAILED;
            } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.Conflict notCancelled) {
                // 400/409: đơn đã kết thúc, hoặc vừa nhận /paid (refund từ chối vì giao dịch chưa PAID)
                result = paidOnOrder(p) ? PaymentStatus.PAID : PaymentStatus.FAILED;
                log.warn("Order từ chối hủy đơn paymentId={} orderId={} => {}", id, p.getOrderId(), result);
            }
        }
        return finish(id, result);
    }

    /** Mỗi đơn chỉ có 1 giao dịch đang chờ và không tạo mới được sau hạn, nên đơn có paidAt nghĩa là đã trả qua giao dịch này. */
    private boolean paidOnOrder(Payment p) {
        return orderClient.get(p.getOrderId()).paidAt() != null;
    }

    private PaymentResponse finish(Long id, PaymentStatus result) {
        log.info("Kết quả ví mô phỏng paymentId={} => {}", id, result);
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
        Integer n = tx.execute(s -> repository.expireOverdue(LocalDateTime.now()));
        if (n != null && n > 0) log.info("Đã chuyển {} giao dịch quá hạn sang EXPIRED", n);
    }

    /** Lọc theo ngày: from <= thời điểm < to + 1 ngày. Đủ 3 phương thức, kể cả khi chưa có giao dịch. */
    public List<PaymentStatsResponse> stats(LocalDate from, LocalDate to) {
        checkRange(from, to);
        LocalDateTime start = start(from), end = end(to);
        Map<Object, Object[]> paid = repository.paidByMethod(start, end).stream().collect(Collectors.toMap(r -> r[0], r -> r));
        Map<Object, Object[]> refunded = refundRepository.refundedByMethod(start, end).stream().collect(Collectors.toMap(r -> r[0], r -> r));
        return Arrays.stream(PaymentMethod.values()).map(m -> {
            Object[] pr = paid.get(m), rr = refunded.get(m);
            return new PaymentStatsResponse(m, pr != null ? ((Number) pr[1]).longValue() : 0,
                    pr != null ? (BigDecimal) pr[2] : BigDecimal.ZERO, rr != null ? (BigDecimal) rr[1] : BigDecimal.ZERO);
        }).toList();
    }

    // ================== Hàm phụ ==================

    static void checkRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Ngày bắt đầu phải trước ngày kết thúc");
        }
    }

    // Không lọc thì dùng mốc rất xa: Postgres không đoán được kiểu của tham số null trong "? is null"
    private static LocalDateTime start(LocalDate from) {
        return from != null ? from.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0);
    }

    private static LocalDateTime end(LocalDate to) {
        return to != null ? to.plusDays(1).atStartOfDay() : LocalDateTime.of(3000, 1, 1, 0, 0);
    }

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
            throw new ConflictException("Giao dịch đã kết thúc, không thể cập nhật");
        }
    }

    private PaymentResponse toResponse(Payment p) {
        List<RefundResponse> refunds = refundRepository.findByPaymentIds(List.of(p.getId())).stream()
                .map(RefundResponse::from).toList();
        return PaymentResponse.from(p, refunds);
    }
}
