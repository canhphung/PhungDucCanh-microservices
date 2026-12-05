package com.phcanh.orderservice.service;

import com.phcanh.orderservice.client.ProductClient;
import com.phcanh.orderservice.dto.OrderInfoRequest;
import com.phcanh.orderservice.dto.OrderItemRequest;
import com.phcanh.orderservice.dto.OrderRequest;
import com.phcanh.orderservice.dto.OrderResponse;
import com.phcanh.orderservice.dto.VariantResponse;
import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderItem;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.exception.ResourceNotFoundException;
import com.phcanh.orderservice.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class OrderService {

    private final OrderRepository repository;
    private final ProductClient productClient;

    public OrderService(OrderRepository repository, ProductClient productClient) {
        this.repository = repository;
        this.productClient = productClient;
    }

    /** Lấy thông tin biến thể từ Product Service (kiểm tra giao tiếp giữa 2 service). */
    public VariantResponse getVariant(Long variantId) {
        return productClient.getVariant(variantId);
    }

    /**
     * GET /api/orders                 => tất cả
     * GET /api/orders?customerId=1    => đơn của 1 khách
     * GET /api/orders?status=PENDING  => lọc theo trạng thái
     */
    public List<OrderResponse> getAll(Long customerId, OrderStatus status) {
        List<Order> orders;
        if (customerId != null) {
            orders = repository.findByCustomerId(customerId);
        } else if (status != null) {
            orders = repository.findByStatus(status);
        } else {
            orders = repository.findAll();
        }
        return orders.stream().map(this::toResponse).toList();
    }

    public OrderResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    private Order findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy đơn hàng id = " + id));
    }

    /**
     * Quy trình đặt hàng (Order gọi Product Service):
     *  1. Với từng dòng: gọi Product Service lấy biến thể (tên, size, màu, giá hiện tại)
     *  2. Kiểm tra biến thể còn bán và đủ tồn kho
     *  3. Tính thành tiền, tổng tiền (giá do server lấy, không tin client)
     *  4. Lưu Order PENDING + các OrderItem (chụp lại tên, size, màu, đơn giá)
     * @Transactional: lỗi giữa chừng thì không lưu gì cả.
     */
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        Order order = new Order();
        order.setCustomerId(request.customerId());
        order.setShippingAddress(request.shippingAddress());
        order.setNote(request.note());
        order.setStatus(OrderStatus.PENDING);

        BigDecimal totalAmount = BigDecimal.ZERO;
        Set<Long> seen = new HashSet<>();

        for (OrderItemRequest input : request.items()) {
            if (!seen.add(input.variantId())) {
                throw new IllegalArgumentException("Biến thể id = " + input.variantId() + " bị lặp trong đơn hàng");
            }

            // Gọi Product Service (không có => 404, Product Service tắt => 503)
            VariantResponse variant = productClient.getVariant(input.variantId());

            if (!Boolean.TRUE.equals(variant.active())) {
                throw new IllegalArgumentException(variant.productName() + " size " + variant.size()
                        + " màu " + variant.color() + " đã ngừng bán");
            }
            // shortcut: chỉ kiểm tra tồn kho, chưa trừ/giữ hàng; làm khi có Inventory Service
            if (variant.quantity() == null || variant.quantity() < input.quantity()) {
                throw new IllegalArgumentException(variant.productName() + " size " + variant.size()
                        + " màu " + variant.color() + " chỉ còn " + variant.quantity() + " đôi");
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

            totalAmount = totalAmount.add(variant.finalPrice()
                    .multiply(BigDecimal.valueOf(input.quantity())));
        }

        order.setTotalAmount(totalAmount);
        return toResponse(repository.save(order)); // cascade = ALL => lưu luôn các OrderItem
    }

    private OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getShippingAddress(),
                order.getNote(),
                order.getCreatedAt(),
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
                                i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()))))
                        .toList()
        );
    }

    /** Chỉ sửa địa chỉ và ghi chú, khi đơn còn PENDING. */
    public OrderResponse updateInfo(Long id, OrderInfoRequest data) {
        Order order = findEntity(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalArgumentException("Chỉ sửa được đơn hàng đang chờ xử lý");
        }
        order.setShippingAddress(data.shippingAddress());
        order.setNote(data.note());
        return toResponse(repository.save(order));
    }

    /** Đổi trạng thái đơn. Đơn đã COMPLETED/CANCELLED thì không đổi được nữa. */
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        Order order = findEntity(id);
        if (order.getStatus() == OrderStatus.COMPLETED
                || order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Đơn hàng đã kết thúc, không thể đổi trạng thái");
        }
        order.setStatus(status);
        return toResponse(repository.save(order));
    }

    /** Chỉ xóa đơn đang chờ hoặc đã hủy. */
    public void delete(Long id) {
        Order order = findEntity(id);
        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Chỉ xóa được đơn đang chờ hoặc đã hủy");
        }
        repository.delete(order); // cascade => xóa luôn chi tiết
    }
}
