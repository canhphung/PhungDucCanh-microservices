package com.phcanh.returnservice.service;

import com.phcanh.returnservice.client.InventoryClient;
import com.phcanh.returnservice.client.OrderClient;
import com.phcanh.returnservice.client.PaymentClient;
import com.phcanh.returnservice.client.ProductClient;
import com.phcanh.returnservice.dto.OrderSummary;
import com.phcanh.returnservice.dto.PageResponse;
import com.phcanh.returnservice.dto.ReturnCreateRequest;
import com.phcanh.returnservice.dto.ReturnResponse;
import com.phcanh.returnservice.dto.ReturnStatsResponse;
import com.phcanh.returnservice.dto.VariantSummary;
import com.phcanh.returnservice.entity.ReturnItem;
import com.phcanh.returnservice.entity.ReturnRequest;
import com.phcanh.returnservice.entity.ReturnStatus;
import com.phcanh.returnservice.entity.ReturnType;
import com.phcanh.returnservice.exception.BadGatewayException;
import com.phcanh.returnservice.exception.BadRequestException;
import com.phcanh.returnservice.exception.ConflictException;
import com.phcanh.returnservice.exception.ResourceNotFoundException;
import com.phcanh.returnservice.repository.ReturnRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Yêu cầu đổi size (EXCHANGE) và trả hàng (RETURN).
 * Duyệt luôn theo thứ tự tiền -> kho -> Order; mỗi bước xong được lưu ngay (refund_id, restocked,
 * order_notified) nên lỗi giữa chừng thì admin bấm duyệt lại, các bước đã xong được bỏ qua.
 */
@Service
public class ReturnService {

    private static final Logger log = LoggerFactory.getLogger(ReturnService.class);

    private static final int RETURN_DAYS = 7;

    private final ReturnRequestRepository repository;
    private final OrderClient orderClient;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;

    public ReturnService(ReturnRequestRepository repository, OrderClient orderClient, ProductClient productClient,
                         InventoryClient inventoryClient, PaymentClient paymentClient) {
        this.repository = repository;
        this.orderClient = orderClient;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
    }

    /** Lọc + phân trang ở DB, mới nhất trước. from/to lọc theo ngày tạo (from <= created_at < to + 1 ngày). */
    @Transactional(readOnly = true)
    public PageResponse<ReturnResponse> search(Long customerId, Long orderId, ReturnStatus status, ReturnType type,
                                               LocalDate from, LocalDate to, int page, int size) {
        requireRange(from, to);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PageResponse.of(repository.search(customerId, orderId, status, type, start(from), end(to), pageable)
                .map(ReturnResponse::from));
    }

    public ReturnResponse getById(Long id, Long customerId) {
        return ReturnResponse.from(find(id, customerId));
    }

    /** Lưu + flush trước để có id làm referenceId, rồi mới giữ size mới; giữ hàng lỗi => rollback yêu cầu. */
    @Transactional
    public ReturnResponse create(ReturnCreateRequest request) {
        OrderSummary order = orderClient.get(request.orderId());
        if (!request.customerId().equals(order.customerId())) {
            throw new BadRequestException("Đơn hàng không thuộc khách hàng này");
        }
        if (!"COMPLETED".equals(order.status())) {
            throw new BadRequestException("Chỉ đổi/trả được đơn đã giao thành công");
        }
        // Đơn COMPLETED từ trước khi có completed_at thì không xác định được hạn => coi như đã quá hạn
        if (order.completedAt() == null || order.completedAt().plusDays(RETURN_DAYS).isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Đã quá thời hạn đổi/trả (7 ngày kể từ khi nhận hàng)");
        }

        // Trước khi cộng số lượng đã yêu cầu, nếu không 2 request cùng lúc đều thấy "còn đủ"
        repository.lockOrder(order.id());
        // Id trùng (dữ liệu Order lỗi) thì giữ dòng đầu, không để toMap ném IllegalStateException
        Map<Long, OrderSummary.Item> orderItems = order.items().stream()
                .collect(Collectors.toMap(OrderSummary.Item::id, Function.identity(), (a, b) -> a));
        Map<Long, Long> used = new HashMap<>();
        repository.sumActiveQuantityByOrderItem(order.id())
                .forEach(row -> used.put((Long) row[0], ((Number) row[1]).longValue()));

        ReturnRequest r = new ReturnRequest();
        r.setCustomerId(request.customerId());
        r.setOrderId(order.id());
        r.setType(request.type());
        r.setReason(request.reason().trim());

        Set<Long> seen = new HashSet<>();
        for (ReturnCreateRequest.Item line : request.items()) {
            OrderSummary.Item oi = orderItems.get(line.orderItemId());
            if (oi == null) throw new BadRequestException("Sản phẩm không thuộc đơn hàng");
            if (!seen.add(line.orderItemId())) throw new BadRequestException("Sản phẩm bị trùng trong yêu cầu");
            if (used.getOrDefault(oi.id(), 0L) + line.quantity() > oi.quantity()) {
                throw new BadRequestException("Số lượng đổi/trả vượt quá số lượng đã mua");
            }

            ReturnItem item = new ReturnItem();
            item.setReturnRequest(r);
            item.setOrderItemId(oi.id());
            item.setProductId(oi.productId());
            item.setVariantId(oi.variantId());
            item.setProductName(oi.productName());
            item.setSize(oi.size());
            item.setColor(oi.color());
            item.setUnitPrice(oi.unitPrice());
            item.setQuantity(line.quantity());
            if (request.type() == ReturnType.EXCHANGE) {
                VariantSummary v = checkNewVariant(oi, line.newVariantId());
                item.setNewVariantId(v.id());
                item.setNewSize(v.size());
            } else if (line.newVariantId() != null) {
                throw new BadRequestException("Yêu cầu trả hàng không chọn size mới");
            }
            r.getItems().add(item);
        }

        if (request.type() == ReturnType.RETURN) {
            r.setRefundAmount(RefundCalculator.proportional(value(r.getItems()), orderItemsAmount(order), order.totalAmount()));
        }
        r = repository.saveAndFlush(r);

        if (request.type() == ReturnType.EXCHANGE) {
            List<InventoryClient.Line> lines = r.getItems().stream()
                    .map(i -> new InventoryClient.Line(i.getNewVariantId(), i.getQuantity())).toList();
            try {
                inventoryClient.reserve(r.getId(), lines);
            } catch (HttpClientErrorException.Conflict outOfStock) {
                log.info("Đổi size bị từ chối do hết hàng, returnRequestId={}", r.getId());
                throw new ConflictException("Size mới đã hết hàng");
            } catch (ResourceAccessException timeout) {
                // Inventory có thể đã giữ hàng nhưng trả lời chậm => trả lại trước khi rollback yêu cầu
                try {
                    inventoryClient.release(r.getId());
                } catch (RestClientException ignored) {
                    // shortcut: release lỗi thì hàng bị giữ mồ côi, admin release tay theo (RETURN, id)
                    log.warn("Trả hàng giữ sau timeout thất bại, cần release tay (RETURN, {})", r.getId(), ignored);
                }
                throw timeout;
            }
        }
        log.info("Tạo yêu cầu {} type={}, orderId={}, customerId={}", r.getId(), r.getType(), r.getOrderId(), r.getCustomerId());
        return ReturnResponse.from(r);
    }

    @Transactional
    public ReturnResponse receive(Long id) {
        ReturnRequest r = lock(id, null);
        requireStatus(r, ReturnStatus.PENDING);
        r.setStatus(ReturnStatus.RECEIVED);
        r.setReceivedAt(LocalDateTime.now());
        log.info("Yêu cầu {} đã nhận hàng (RECEIVED)", id);
        return ReturnResponse.from(r);
    }

    /** Khách hủy khi còn PENDING; EXCHANGE thì trả size mới đang giữ (lỗi => giữ PENDING, 503). */
    @Transactional
    public ReturnResponse cancel(Long id, Long customerId) {
        ReturnRequest r = lock(id, customerId);
        requireStatus(r, ReturnStatus.PENDING);
        if (r.getType() == ReturnType.EXCHANGE) inventoryClient.release(id);
        r.setStatus(ReturnStatus.CANCELLED);
        r.setProcessedAt(LocalDateTime.now());
        log.info("Yêu cầu {} bị khách hủy (CANCELLED)", id);
        return ReturnResponse.from(r);
    }

    /** Từ chối khi PENDING hoặc RECEIVED. Không nhập kho vì giày được gửi trả lại khách. */
    @Transactional
    public ReturnResponse reject(Long id, String adminNote) {
        if (adminNote == null || adminNote.isBlank()) {
            throw new BadRequestException("Vui lòng nhập lý do từ chối");
        }
        ReturnRequest r = lock(id, null);
        requireStatus(r, ReturnStatus.PENDING, ReturnStatus.RECEIVED);
        // Duyệt dở (đã hoàn tiền hoặc đã nhập kho) thì chỉ được bấm duyệt lại cho xong, không từ chối nữa
        if (r.getRefundId() != null || r.isRestocked()) {
            throw new ConflictException("Yêu cầu đã được duyệt một phần, vui lòng bấm duyệt lại để hoàn tất");
        }
        if (r.getType() == ReturnType.EXCHANGE) inventoryClient.release(id);
        r.setStatus(ReturnStatus.REJECTED);
        r.setAdminNote(adminNote.trim());
        r.setProcessedAt(LocalDateTime.now());
        log.info("Yêu cầu {} bị từ chối (REJECTED)", id);
        return ReturnResponse.from(r);
    }

    /**
     * Không @Transactional: mỗi bước lưu ngay sau khi service kia làm xong.
     * RETURN: hoàn tiền -> nhập kho -> APPROVED -> báo Order. EXCHANGE: nhập kho -> xuất size mới -> APPROVED.
     */
    public ReturnResponse approve(Long id, String adminNote) {
        ReturnRequest r = find(id, null);
        if (r.getStatus() == ReturnStatus.APPROVED && r.getType() == ReturnType.RETURN && !r.isOrderNotified()) {
            return ReturnResponse.from(notifyOrder(r));
        }
        requireStatus(r, ReturnStatus.RECEIVED);

        if (r.getType() == ReturnType.RETURN && r.getRefundId() == null) {
            BigDecimal amount = finalRefundAmount(r, orderClient.get(r.getOrderId()));
            r.setRefundAmount(amount);
            if (amount.signum() > 0) r.setRefundId(paymentClient.refund(r.getOrderId(), id, amount));
            r = repository.save(r);
            log.info("Yêu cầu {} đã hoàn tiền amount={}, refundId={}", id, amount, r.getRefundId());
        }
        if (!r.isRestocked()) {
            inventoryClient.importReturned(id, r.getItems().stream()
                    .map(i -> new InventoryClient.Line(i.getVariantId(), i.getQuantity())).toList());
            r.setRestocked(true);
            r = repository.save(r);
            log.info("Yêu cầu {} đã nhập lại kho", id);
        }
        if (r.getType() == ReturnType.EXCHANGE) inventoryClient.commit(id);

        r.setStatus(ReturnStatus.APPROVED);
        r.setProcessedAt(LocalDateTime.now());
        if (adminNote != null && !adminNote.isBlank()) r.setAdminNote(adminNote.trim());
        r = repository.save(r);
        log.info("Yêu cầu {} đã duyệt (APPROVED), type={}", id, r.getType());
        return ReturnResponse.from(r.getType() == ReturnType.RETURN ? notifyOrder(r) : r);
    }

    /** Lọc theo ngày tạo: from <= created_at < to + 1 ngày. Map có đủ mọi loại/trạng thái, kể cả 0. */
    public ReturnStatsResponse stats(LocalDate from, LocalDate to) {
        requireRange(from, to);
        LocalDateTime start = start(from);
        LocalDateTime end = end(to);
        Map<ReturnType, Long> byType = new EnumMap<>(ReturnType.class);
        Map<ReturnStatus, Long> byStatus = new EnumMap<>(ReturnStatus.class);
        for (ReturnType t : ReturnType.values()) byType.put(t, 0L);
        for (ReturnStatus s : ReturnStatus.values()) byStatus.put(s, 0L);
        for (Object[] row : repository.countByTypeAndStatus(start, end)) {
            long count = ((Number) row[2]).longValue();
            byType.merge((ReturnType) row[0], count, Long::sum);
            byStatus.merge((ReturnStatus) row[1], count, Long::sum);
        }
        return new ReturnStatsResponse(byType, byStatus, repository.approvedQuantity(start, end));
    }

    // ================== Hàm phụ ==================

    private static void requireRange(LocalDate from, LocalDate to) {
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

    private ReturnRequest find(Long id, Long customerId) {
        return repository.findWithItemsById(id)
                .filter(r -> customerId == null || customerId.equals(r.getCustomerId()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu"));
    }

    // Dùng trong @Transactional: khóa dòng tới hết transaction
    private ReturnRequest lock(Long id, Long customerId) {
        return repository.lockById(id)
                .filter(r -> customerId == null || customerId.equals(r.getCustomerId()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu"));
    }

    private static void requireStatus(ReturnRequest r, ReturnStatus... allowed) {
        for (ReturnStatus s : allowed) if (r.getStatus() == s) return;
        throw new ConflictException("Yêu cầu ở trạng thái " + r.getStatus() + ", không thể thực hiện thao tác này");
    }

    private VariantSummary checkNewVariant(OrderSummary.Item old, Long newVariantId) {
        if (newVariantId == null) throw new BadRequestException("Vui lòng chọn size mới");
        VariantSummary v = productClient.getVariant(newVariantId);
        if (!Objects.equals(old.productId(), v.productId()) || old.color() == null || !old.color().equalsIgnoreCase(v.color())) {
            throw new BadRequestException("Size mới phải cùng mẫu và cùng màu");
        }
        if (old.size() == null || old.size().equalsIgnoreCase(v.size())) {
            throw new BadRequestException("Size mới phải khác size đang có");
        }
        if (!Boolean.TRUE.equals(v.active()) || Boolean.FALSE.equals(v.productActive())) {
            throw new BadRequestException("Size mới đã ngừng kinh doanh");
        }
        return v;
    }

    /** Lần trả cuối của đơn thì hoàn phần còn lại, các lần khác theo tỷ lệ. */
    private BigDecimal finalRefundAmount(ReturnRequest r, OrderSummary order) {
        int purchased = order.items().stream().mapToInt(OrderSummary.Item::quantity).sum();
        int thisQuantity = r.getItems().stream().mapToInt(ReturnItem::getQuantity).sum();
        boolean last = repository.sumRefundedQuantity(r.getOrderId(), r.getId()) + thisQuantity >= purchased;
        return RefundCalculator.atApprove(value(r.getItems()), orderItemsAmount(order), order.totalAmount(),
                last, repository.sumRefundedAmount(r.getOrderId(), r.getId()));
    }

    /** Order lỗi: vẫn để APPROVED (tiền, kho đã xong), order_notified=false để bấm duyệt lại chỉ chạy bước này. */
    private ReturnRequest notifyOrder(ReturnRequest r) {
        try {
            orderClient.returns(r.getOrderId(), r.getId(), r.getItems().stream()
                    .map(i -> new OrderClient.Line(i.getOrderItemId(), i.getQuantity())).toList(), r.getRefundAmount());
        } catch (RestClientException e) {
            log.warn("Báo Order thất bại, returnRequestId={}, orderId={}", r.getId(), r.getOrderId(), e);
            throw new BadGatewayException("Đã duyệt, chưa cập nhật được đơn hàng, vui lòng bấm duyệt lại");
        }
        r.setOrderNotified(true);
        log.info("Yêu cầu {} đã báo Order {}", r.getId(), r.getOrderId());
        return repository.save(r);
    }

    private static BigDecimal value(List<ReturnItem> items) {
        return items.stream().map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal orderItemsAmount(OrderSummary order) {
        return order.items().stream().map(i -> i.unitPrice().multiply(BigDecimal.valueOf(i.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
