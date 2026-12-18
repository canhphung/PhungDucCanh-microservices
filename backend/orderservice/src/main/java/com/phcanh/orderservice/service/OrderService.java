package com.phcanh.orderservice.service;

import com.phcanh.orderservice.messaging.OrderEventProducer;
import com.phcanh.orderservice.client.CustomerClient;
import com.phcanh.orderservice.client.InventoryClient;
import com.phcanh.orderservice.client.PaymentClient;
import com.phcanh.orderservice.client.ProductClient;
import com.phcanh.orderservice.client.PromotionClient;
import com.phcanh.orderservice.dto.CancelOrderRequest;
import com.phcanh.orderservice.dto.OrderInfoRequest;
import com.phcanh.orderservice.dto.OrderItemRequest;
import com.phcanh.orderservice.dto.OrderPaidRequest;
import com.phcanh.orderservice.dto.OrderRequest;
import com.phcanh.orderservice.dto.OrderResponse;
import com.phcanh.orderservice.dto.OrderReturnRequest;
import com.phcanh.orderservice.dto.OrderStatsResponse;
import com.phcanh.orderservice.dto.PageResponse;
import com.phcanh.orderservice.dto.PurchaseCheckResponse;
import com.phcanh.orderservice.dto.TopProductResponse;
import com.phcanh.orderservice.dto.ShippingInfoResponse;
import com.phcanh.orderservice.dto.VariantResponse;
import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderItem;
import com.phcanh.orderservice.entity.OrderReturn;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.entity.PaymentMethod;
import com.phcanh.orderservice.exception.BadRequestException;
import com.phcanh.orderservice.exception.ConflictException;
import com.phcanh.orderservice.exception.GlobalExceptionHandler;
import com.phcanh.orderservice.exception.ResourceNotFoundException;
import com.phcanh.orderservice.repository.OrderRepository;
import com.phcanh.orderservice.repository.OrderReturnRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repository;
    private final ProductClient productClient;
    private final CustomerClient customerClient;
    private final InventoryClient inventoryClient;
    private final PromotionClient promotionClient;
    private final PaymentClient paymentClient;
    private final OrderEventProducer orderEventProducer;
    private final OrderReturnRepository returnRepository;

    public OrderService(OrderRepository repository, ProductClient productClient, CustomerClient customerClient,
                        InventoryClient inventoryClient, PromotionClient promotionClient, PaymentClient paymentClient,
                        OrderEventProducer orderEventProducer, OrderReturnRepository returnRepository) {
        this.repository = repository;
        this.returnRepository = returnRepository;
        this.productClient = productClient;
        this.customerClient = customerClient;
        this.inventoryClient = inventoryClient;
        this.promotionClient = promotionClient;
        this.paymentClient = paymentClient;
        this.orderEventProducer = orderEventProducer;
    }

    // Chuyển trạng thái Admin được làm bằng PATCH /status. Hủy đơn đi qua POST /cancel để trả hàng về kho.
    private static final Map<OrderStatus, OrderStatus> NEXT_STATUS = Map.of(
            OrderStatus.PENDING, OrderStatus.CONFIRMED,
            OrderStatus.CONFIRMED, OrderStatus.SHIPPING,
            OrderStatus.SHIPPING, OrderStatus.COMPLETED);

    /**
     * GET /api/orders?customerId=&status=&paymentMethod=&from=&to=&q=&page=&size=
     * Mọi bộ lọc tùy chọn, kết hợp AND; lọc + phân trang ở DB, mới nhất trước.
     * q: id đơn (số, có thể kèm #), tên hoặc sđt người nhận.
     */
    public PageResponse<OrderResponse> search(Long customerId, OrderStatus status, PaymentMethod paymentMethod,
                                              LocalDate from, LocalDate to, String q, int page, int size) {
        checkRange(from, to);
        String keyword = q != null && !q.isBlank() ? q.trim() : null;
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (customerId != null) where.add(cb.equal(root.get("customerId"), customerId));
            if (status != null) where.add(cb.equal(root.get("status"), status));
            if (paymentMethod != null) where.add(cb.equal(root.get("paymentMethod"), paymentMethod));
            if (from != null) where.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay()));
            if (to != null) where.add(cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay()));
            if (keyword != null) {
                String like = "%" + keyword.toLowerCase() + "%";
                List<Predicate> any = new ArrayList<>(List.of(
                        cb.like(cb.lower(root.get("receiverName")), like),
                        cb.like(root.get("receiverPhone"), like)));
                Long id = parseId(keyword);
                if (id != null) any.add(cb.equal(root.get("id"), id));
                where.add(cb.or(any.toArray(Predicate[]::new)));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.of(repository.findAll(spec, pageable).map(this::toResponse));
    }

    // "#12" hoặc "12" => 12; không phải số => null
    static Long parseId(String keyword) {
        String digits = keyword.startsWith("#") ? keyword.substring(1) : keyword;
        if (digits.isEmpty() || digits.length() > 18 || !digits.chars().allMatch(Character::isDigit)) return null;
        return Long.parseLong(digits);
    }

    static void checkRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Ngày bắt đầu phải trước ngày kết thúc");
        }
    }

    /** customerId != null (Client): đơn của khách khác => 404 như không tồn tại. */
    public OrderResponse getById(Long id, Long customerId) {
        return toResponse(findEntity(id, customerId));
    }

    private Order lock(Long id) {
        return repository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng id = " + id));
    }

    private Order findEntity(Long id, Long customerId) {
        return repository.findById(id)
                .filter(o -> customerId == null || customerId.equals(o.getCustomerId()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy đơn hàng id = " + id));
    }

    /**
     * Quy trình đặt hàng (Order gọi Customer, Product, Promotion, Inventory):
     *  1. Customer: khách bị khóa thì từ chối; chụp người nhận + địa chỉ vào đơn
     *  2. Product (1 lần cho mọi biến thể): tên, size, màu, giá hiện tại; biến thể/mẫu ngừng bán thì từ chối
     *  3. Có mã: Promotion validate, mã không dùng được thì dừng trước khi lưu đơn
     *  4. Lưu Order PENDING (saveAndFlush để có orderId)
     *  5. Có mã: Promotion redeem ghi lượt dùng, trả số tiền giảm cuối cùng
     *  6. Inventory giữ hàng cho orderId: đủ hết hoặc không giữ gì, thiếu hàng => 409 "... chỉ còn n đôi"
     * @Transactional: bước nào lỗi thì đơn không được lưu; lượt mã/hàng đã giữ ở service khác được trả lại.
     */
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        ShippingInfoResponse shipping;
        try {
            shipping = customerClient.getShippingInfo(request.customerId(), request.addressId());
        } catch (HttpClientErrorException.NotFound e) {
            // Khách/địa chỉ không tồn tại là yêu cầu đặt hàng sai => 400, giữ nguyên message của Customer
            Map<?, ?> body = GlobalExceptionHandler.readBody(e);
            throw new BadRequestException(body != null && body.get("message") != null
                    ? body.get("message").toString() : "Không tìm thấy khách hàng hoặc địa chỉ");
        }
        if ("LOCKED".equals(shipping.status())) {
            throw new BadRequestException("Tài khoản đã bị khóa, không thể đặt hàng");
        }

        Set<Long> seen = new HashSet<>();
        for (OrderItemRequest input : request.items()) {
            if (!seen.add(input.variantId())) {
                throw new BadRequestException("Biến thể id = " + input.variantId() + " bị lặp trong đơn hàng");
            }
        }
        // Gọi Product 1 lần (Product tắt => 503). Biến thể không có là khách gửi sai => 400
        Map<Long, VariantResponse> variants;
        try {
            variants = productClient.getVariants(seen).stream()
                    .collect(Collectors.toMap(VariantResponse::id, v -> v, (a, b) -> a));
        } catch (HttpClientErrorException.NotFound e) {
            Map<?, ?> body = GlobalExceptionHandler.readBody(e);
            throw new BadRequestException(body != null && body.get("message") != null
                    ? body.get("message").toString() : "Không tìm thấy sản phẩm trong đơn hàng");
        }

        Order order = new Order();
        order.setCustomerId(request.customerId());
        order.setReceiverName(shipping.receiverName());
        order.setReceiverPhone(shipping.receiverPhone());
        order.setShippingAddress(shipping.fullAddress());
        order.setNote(request.note());
        order.setPaymentMethod(request.paymentMethod());
        order.setStatus(OrderStatus.PENDING);

        BigDecimal subtotal = BigDecimal.ZERO;
        List<PromotionClient.Line> voucherLines = new ArrayList<>();
        for (OrderItemRequest input : request.items()) {
            VariantResponse variant = variants.get(input.variantId());
            if (variant == null) {
                throw new BadRequestException("Không tìm thấy biến thể id = " + input.variantId());
            }
            if (!Boolean.TRUE.equals(variant.active()) || !Boolean.TRUE.equals(variant.productActive())) {
                throw new BadRequestException(variant.productName() + " size " + variant.size()
                        + " màu " + variant.color() + " đã ngừng bán");
            }

            OrderItem item = new OrderItem();
            item.setProductId(variant.productId());
            item.setVariantId(variant.id());
            item.setProductName(variant.productName());
            item.setSize(variant.size());
            item.setColor(variant.color());
            item.setUnitPrice(variant.finalPrice());
            item.setQuantity(input.quantity());
            item.setOrder(order); // field "order" bị @JsonIgnore nên phải gán bằng code
            order.getItems().add(item);

            BigDecimal lineTotal = variant.finalPrice().multiply(BigDecimal.valueOf(input.quantity()));
            subtotal = subtotal.add(lineTotal);
            voucherLines.add(new PromotionClient.Line(variant.id(), variant.brandId(), variant.categoryId(), lineTotal));
        }
        String voucherCode = request.voucherCode() != null && !request.voucherCode().isBlank()
                ? request.voucherCode().trim().toUpperCase() : null;
        if (voucherCode != null) {
            promotionClient.validate(voucherCode, request.customerId(), voucherLines);
        }
        order.setSubtotal(subtotal);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setTotalAmount(subtotal);
        Order saved = repository.saveAndFlush(order); // cascade = ALL => lưu luôn các OrderItem

        if (voucherCode != null) {
            PromotionClient.Discount discount;
            try {
                discount = promotionClient.redeem(voucherCode, request.customerId(), saved.getId(), voucherLines);
            } catch (RuntimeException redeemFailed) {
                // Promotion có thể đã ghi lượt nhưng trả lời chậm/rỗng: trả lượt rồi mới rollback đơn (không có lượt thì bên kia vẫn 204)
                releaseVoucherQuietly(saved.getId(), voucherCode, request.customerId());
                throw redeemFailed;
            }
            saved.setVoucherCode(voucherCode);
            saved.setDiscountAmount(discount.discountAmount());
            saved.setTotalAmount(subtotal.subtract(discount.discountAmount()));
        }

        List<InventoryClient.Line> lines = request.items().stream()
                .map(i -> new InventoryClient.Line(i.variantId(), i.quantity())).toList();
        try {
            inventoryClient.reserve(saved.getId(), lines);
        } catch (RuntimeException reserveFailed) {
            if (reserveFailed instanceof ResourceAccessException) {
                // Có thể Inventory đã giữ hàng nhưng trả lời chậm: trả lại cho chắc rồi mới rollback đơn
                // shortcut: release cũng lỗi thì còn hàng giữ mồ côi, Admin release thủ công ORDER/{id}
                try {
                    inventoryClient.release(saved.getId());
                } catch (RuntimeException releaseFailed) {
                    // giữ lỗi gốc (503) cho khách
                    log.warn("Không trả được hàng giữ cho đơn #{} sau lỗi reserve: {}", saved.getId(), releaseFailed.getMessage());
                }
            }
            // Đơn sẽ bị rollback nên lượt mã vừa ghi phải trả lại
            if (voucherCode != null) releaseVoucherQuietly(saved.getId(), voucherCode, request.customerId());
            throw reserveFailed;
        }
        // Customer gửi thông báo đặt hàng bất đồng bộ (gửi sau khi commit, đơn rollback thì không gửi)
        orderEventProducer.created(saved.getId(), saved.getCustomerId());
        log.info("Tạo đơn #{} khách {} tổng {} ({})", saved.getId(), saved.getCustomerId(), saved.getTotalAmount(), saved.getPaymentMethod());
        return toResponse(saved);
    }

    // shortcut: release lỗi thì lượt mã bị giữ cho đơn không tồn tại, Admin xem ở lịch sử mã. Gọi lại release là đủ
    private void releaseVoucherQuietly(Long orderId, String code, Long customerId) {
        try {
            promotionClient.release(orderId, code, customerId);
        } catch (RuntimeException e) {
            // giữ lỗi gốc cho khách
            log.warn("Không trả được lượt mã {} của đơn #{}: {}", code, orderId, e.getMessage());
        }
    }

    private OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getStatus(),
                methodOf(order),
                // Đơn tạo trước khi có Promotion: tiền hàng = tổng tiền, không giảm
                order.getSubtotal() != null ? order.getSubtotal() : order.getTotalAmount(),
                order.getVoucherCode(),
                order.getDiscountAmount() != null ? order.getDiscountAmount() : BigDecimal.ZERO,
                order.getTotalAmount(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getNote(),
                order.getCancelReason(),
                order.getCreatedAt(),
                order.getPaidAt(),
                order.getCompletedAt(),
                order.getItems().stream()
                        .map(i -> new OrderResponse.Item(
                                i.getId(),
                                i.getProductId(),
                                i.getVariantId(),
                                i.getProductName(),
                                i.getSize(),
                                i.getColor(),
                                i.getUnitPrice(),
                                i.getQuantity(),
                                returnedOf(i),
                                i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()))))
                        .toList()
        );
    }

    // Dòng tạo trước khi có cột returned_quantity có thể null
    private static int returnedOf(OrderItem item) {
        return item.getReturnedQuantity() != null ? item.getReturnedQuantity() : 0;
    }

    // Đơn tạo trước khi có Payment không có phương thức => coi như COD
    private static PaymentMethod methodOf(Order order) {
        return order.getPaymentMethod() != null ? order.getPaymentMethod() : PaymentMethod.COD;
    }

    /**
     * Payment báo đã thanh toán online: PENDING -> CONFIRMED, đặt paidAt.
     * Gọi lại cùng paymentId khi đơn đã CONFIRMED trở đi => trả đơn hiện tại (idempotent).
     */
    @Transactional
    public OrderResponse paid(Long id, OrderPaidRequest request) {
        Order order = lock(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            if (order.getPaidAt() != null && request.paymentId().equals(order.getPaymentId())) return toResponse(order);
            // Giữ 400 (không 409): Payment bắt HttpClientErrorException.BadRequest để nhận ra đơn đã hủy
            throw new BadRequestException("Đơn hàng không còn chờ thanh toán");
        }
        if (methodOf(order) == PaymentMethod.COD) {
            throw new BadRequestException("Đơn thanh toán khi nhận hàng không thanh toán online");
        }
        if (request.amount().compareTo(order.getTotalAmount()) != 0) {
            throw new BadRequestException("Số tiền thanh toán không khớp");
        }
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaidAt(LocalDateTime.now());
        order.setPaymentId(request.paymentId());
        log.info("Đơn #{} đã thanh toán online, payment {}", id, request.paymentId());
        return toResponse(order);
    }

    /** Chỉ sửa địa chỉ và ghi chú, khi đơn còn PENDING. */
    public OrderResponse updateInfo(Long id, Long customerId, OrderInfoRequest data) {
        Order order = findEntity(id, customerId);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Chỉ sửa được đơn hàng đang chờ xử lý");
        }
        order.setShippingAddress(data.shippingAddress());
        order.setNote(data.note());
        return toResponse(repository.save(order));
    }

    /**
     * Admin đổi trạng thái theo đúng thứ tự PENDING -> CONFIRMED -> SHIPPING -> COMPLETED.
     * Sang SHIPPING thì Inventory xuất kho phần đang giữ (bất đồng bộ); sang COMPLETED thì gọi lại commit đồng bộ,
     * Inventory/Payment lỗi thì giữ nguyên trạng thái.
     */
    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        Order order = lock(id);
        if (status == OrderStatus.CANCELLED) {
            throw new BadRequestException("Hãy dùng chức năng hủy đơn để trả hàng về kho");
        }
        if (NEXT_STATUS.get(order.getStatus()) != status) {
            throw new ConflictException("Không thể chuyển đơn từ " + order.getStatus() + " sang " + status);
        }
        boolean cod = methodOf(order) == PaymentMethod.COD;
        if (status == OrderStatus.CONFIRMED && !cod) {
            throw new ConflictException("Đơn thanh toán online được xác nhận tự động khi khách thanh toán xong");
        }
        if (status == OrderStatus.COMPLETED && cod) {
            // Giao xong = đã thu tiền: Payment xác nhận trước, lỗi thì giữ SHIPPING (503) để Admin thử lại.
            // Giao dịch COD được tạo ở bước này (đơn đã SHIPPING), để Return có khoản PAID mà hoàn tiền
            List<PaymentClient.Payment> payments = paymentClient.findByOrder(order.getId());
            if (payments.stream().noneMatch(p -> "PAID".equals(p.status()) || "PENDING".equals(p.status()))) {
                payments = List.of(paymentClient.create(order.getId(), order.getCustomerId()));
            }
            for (PaymentClient.Payment p : payments) {
                if ("PENDING".equals(p.status())) paymentClient.confirm(p.id());
            }
            order.setPaidAt(LocalDateTime.now());
        }
        if (status == OrderStatus.COMPLETED) {
            // Gửi lại lệnh xuất kho (đồng bộ, idempotent): message order.shipping có thể đã vào DLQ.
            // Inventory lỗi => ném ra, giữ SHIPPING để Admin thử lại
            inventoryClient.commit(order.getId());
            order.setCompletedAt(LocalDateTime.now());
        }
        if (status == OrderStatus.SHIPPING) {
            // Inventory xuất kho bất đồng bộ qua RabbitMQ (gửi sau khi commit), Inventory tắt cũng không chặn giao hàng
            orderEventProducer.shipping(order.getId(), order.getCustomerId());
        }
        log.info("Đơn #{}: {} -> {}", id, order.getStatus(), status);
        order.setStatus(status);
        return toResponse(repository.save(order));
    }

    /**
     * Hủy đơn và trả hàng đang giữ về kho.
     * Khách (customerId != null): chỉ đơn PENDING của chính mình. Admin (customerId == null): PENDING hoặc CONFIRMED.
     * Hủy lại đơn đã hủy thì trả về đơn hiện tại (gọi lại an toàn).
     */
    @Transactional
    public OrderResponse cancel(Long id, CancelOrderRequest request) {
        Order order = lock(id);
        Long customerId = request != null ? request.customerId() : null;
        if (customerId != null && !customerId.equals(order.getCustomerId())) {
            // Như GET/PUT: đơn của khách khác coi như không tồn tại
            throw new ResourceNotFoundException("Không tìm thấy đơn hàng id = " + id);
        }
        switch (order.getStatus()) {
            case CANCELLED -> {
                // Hủy lại = gửi lại lệnh trả kho (release idempotent; lần trước RabbitMQ lẫn Inventory có thể cùng lỗi,
                // hoặc message đã vào DLQ) và thử trả lượt mã lần nữa (lần trước Promotion có thể đang tắt)
                orderEventProducer.cancelled(order.getId(), order.getCustomerId(), order.getCancelReason());
                if (order.getVoucherCode() != null) {
                    releaseVoucherQuietly(order.getId(), order.getVoucherCode(), order.getCustomerId());
                }
                return toResponse(order);
            }
            // Giữ 400 (không 409): Payment bắt HttpClientErrorException.BadRequest khi hủy đơn đã kết thúc
            case SHIPPING, COMPLETED, RETURNED -> throw new BadRequestException("Đơn đang giao hoặc đã giao, không thể hủy");
            case CONFIRMED -> {
                if (customerId != null) {
                    throw new BadRequestException("Đơn đã được xác nhận, vui lòng liên hệ cửa hàng để hủy");
                }
            }
            default -> { }
        }
        // Đơn đã trả tiền: tạo yêu cầu hoàn TRƯỚC (Payment lỗi => chưa đụng gì, đơn giữ nguyên để thử lại).
        // Payment idempotent theo orderId nên hủy lại không hoàn 2 lần
        if (order.getPaidAt() != null) {
            paymentClient.refundCancelledOrder(order.getId(), order.getTotalAmount(), reasonOf(request, customerId));
        }
        // Trả hàng về kho bất đồng bộ qua RabbitMQ (gửi sau khi commit; Inventory tắt thì message chờ trong queue).
        // Promotion lỗi thì vẫn hủy; bấm hủy lại để trả lượt mã
        orderEventProducer.cancelled(order.getId(), order.getCustomerId(), reasonOf(request, customerId));
        if (order.getVoucherCode() != null) {
            releaseVoucherQuietly(order.getId(), order.getVoucherCode(), order.getCustomerId());
        }
        log.info("Hủy đơn #{} ({} -> CANCELLED)", id, order.getStatus());
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reasonOf(request, customerId));
        return toResponse(repository.save(order));
    }

    private static String reasonOf(CancelOrderRequest request, Long customerId) {
        return request != null && request.reason() != null && !request.reason().isBlank()
                ? request.reason().trim() : (customerId != null ? "Khách hủy đơn" : "Cửa hàng hủy đơn");
    }

    /** Job hết hạn: chỉ hủy nếu đơn vẫn PENDING lúc khóa (khách có thể vừa thanh toán xong). */
    @Transactional
    public void cancelIfPending(Long id, CancelOrderRequest request) {
        if (lock(id).getStatus() == OrderStatus.PENDING) cancel(id, request);
    }

    /**
     * Job nhắc thanh toán: khóa đơn, còn cần nhắc thì đặt cờ và gửi message trong cùng transaction.
     * RabbitMQ lỗi => ném ra, rollback cờ, lần chạy sau nhắc lại.
     */
    @Transactional
    public void remindPaymentIfDue(Long id) {
        Order order = lock(id);
        if (!needsPaymentReminder(order)) return; // khách vừa thanh toán / đã nhắc / đơn đã hủy
        order.setPaymentRemindedAt(LocalDateTime.now());
        orderEventProducer.paymentReminder(order.getId(), order.getCustomerId());
        repository.save(order);
    }

    static boolean needsPaymentReminder(Order order) {
        return order.getStatus() == OrderStatus.PENDING && order.getPaidAt() == null && order.getPaymentRemindedAt() == null;
    }

    /**
     * Return báo đã duyệt trả hàng: cộng returnedQuantity, trả hết mọi dòng thì đơn -> RETURNED.
     * Gọi lại cùng returnRequestId => trả đơn hiện tại, không cộng lần hai.
     */
    @Transactional
    public OrderResponse addReturn(Long id, OrderReturnRequest request) {
        Order order = lock(id); // khóa đơn trước: 2 lần gọi cùng returnRequestId chạy lần lượt, lần sau thấy dòng đã lưu
        if (returnRepository.existsByReturnRequestId(request.returnRequestId())) return toResponse(order);
        applyReturn(order, request.items());
        OrderReturn record = new OrderReturn();
        record.setOrder(order);
        record.setReturnRequestId(request.returnRequestId());
        record.setRefundAmount(request.refundAmount());
        returnRepository.save(record);
        log.info("Đơn #{} nhận trả hàng, returnRequest {}, trạng thái {}", id, request.returnRequestId(), order.getStatus());
        return toResponse(order);
    }

    // Lỗi giữa chừng thì ném ra, @Transactional rollback mọi dòng đã cộng
    static void applyReturn(Order order, List<OrderReturnRequest.Line> lines) {
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new ConflictException("Chỉ trả hàng được với đơn đã giao thành công");
        }
        Map<Long, OrderItem> items = order.getItems().stream().collect(Collectors.toMap(OrderItem::getId, i -> i));
        for (OrderReturnRequest.Line line : lines) {
            OrderItem item = items.get(line.orderItemId());
            if (item == null) {
                throw new BadRequestException("Sản phẩm id = " + line.orderItemId() + " không thuộc đơn hàng");
            }
            int returned = returnedOf(item) + line.quantity();
            if (returned > item.getQuantity()) {
                throw new BadRequestException("Số lượng trả vượt quá số lượng đã mua");
            }
            item.setReturnedQuantity(returned);
        }
        if (order.getItems().stream().allMatch(i -> returnedOf(i) == i.getQuantity())) {
            order.setStatus(OrderStatus.RETURNED);
        }
    }

    /** variantId != null: phải nhận đúng biến thể đó (đánh giá ghi size công khai). */
    public PurchaseCheckResponse purchased(Long customerId, Long productId, Long variantId) {
        return new PurchaseCheckResponse(variantId != null
                ? repository.existsByCustomerIdAndStatusAndItems_ProductIdAndItems_VariantId(customerId, OrderStatus.COMPLETED, productId, variantId)
                : repository.existsByCustomerIdAndStatusAndItems_ProductId(customerId, OrderStatus.COMPLETED, productId));
    }

    /** Lọc theo ngày: from <= thời điểm < to + 1 ngày. */
    public OrderStatsResponse stats(LocalDate from, LocalDate to) {
        checkRange(from, to);
        // Không lọc thì dùng mốc rất xa: Postgres không đoán được kiểu của tham số null trong "? is null"
        LocalDateTime start = from != null ? from.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0);
        LocalDateTime end = to != null ? to.plusDays(1).atStartOfDay() : LocalDateTime.of(3000, 1, 1, 0, 0);

        List<OrderStatsResponse.DailyRevenue> byDay = revenueByDay(repository.completedRevenue(start, end));
        BigDecimal revenue = byDay.stream().map(OrderStatsResponse.DailyRevenue::revenue).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) counts.put(s, 0L);
        for (Object[] r : repository.countByStatus(start, end)) counts.put((OrderStatus) r[0], ((Number) r[1]).longValue());

        List<OrderStatsResponse.TopVariant> top = repository.topVariants(start, end, PageRequest.of(0, 10)).stream()
                .map(r -> new OrderStatsResponse.TopVariant((Long) r[0], (String) r[1], (String) r[2], (String) r[3],
                        ((Number) r[4]).longValue()))
                .toList();
        return new OrderStatsResponse(revenue, byDay, counts, top, repository.pairsSold());
    }

    // [thời điểm giao, total_amount - đã hoàn] => doanh thu và số đơn mỗi ngày, ngày tăng dần
    static List<OrderStatsResponse.DailyRevenue> revenueByDay(List<Object[]> rows) {
        Map<LocalDate, BigDecimal> revenue = new TreeMap<>();
        Map<LocalDate, Long> count = new HashMap<>();
        for (Object[] r : rows) {
            LocalDate day = ((LocalDateTime) r[0]).toLocalDate();
            revenue.merge(day, (BigDecimal) r[1], BigDecimal::add);
            count.merge(day, 1L, Long::sum);
        }
        return revenue.entrySet().stream()
                .map(e -> new OrderStatsResponse.DailyRevenue(e.getKey(), e.getValue(), count.get(e.getKey())))
                .toList();
    }

    public List<TopProductResponse> topProducts(int limit) {
        if (limit < 1 || limit > 50) {
            throw new BadRequestException("limit phải từ 1 đến 50");
        }
        return repository.topProducts(PageRequest.of(0, limit)).stream()
                .map(r -> new TopProductResponse((Long) r[0], ((Number) r[1]).longValue()))
                .toList();
    }

    /** Chỉ xóa đơn đã hủy (hàng đã được trả về kho). Đơn đang chờ phải hủy trước. */
    public void delete(Long id) {
        Order order = findEntity(id, null);
        if (order.getStatus() != OrderStatus.CANCELLED) {
            throw new ConflictException("Chỉ xóa được đơn đã hủy, hãy hủy đơn trước");
        }
        repository.delete(order); // cascade => xóa luôn chi tiết
        log.info("Xóa đơn #{}", id);
    }
}
