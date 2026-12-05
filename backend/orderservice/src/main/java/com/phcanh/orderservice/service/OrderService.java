package com.phcanh.orderservice.service;

import com.phcanh.orderservice.client.ProductClient;
import com.phcanh.orderservice.dto.VariantResponse;
import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderItem;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.exception.ResourceNotFoundException;
import com.phcanh.orderservice.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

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
    public List<Order> getAll(Long customerId, OrderStatus status) {
        if (customerId != null) {
            return repository.findByCustomerId(customerId);
        }
        if (status != null) {
            return repository.findByStatus(status);
        }
        return repository.findAll();
    }

    public Order getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy đơn hàng id = " + id));
    }

    /**
     * Tạo đơn hàng kèm danh sách chi tiết.
     * @Transactional: lưu đơn + các chi tiết trong 1 giao dịch,
     * lỗi giữa chừng thì không lưu gì cả.
     */
    @Transactional
    public Order create(Order data) {
        if (data.getItems() == null || data.getItems().isEmpty()) {
            throw new IllegalArgumentException("Đơn hàng phải có ít nhất 1 sản phẩm");
        }

        Order order = new Order();
        order.setCustomerId(data.getCustomerId());
        order.setShippingAddress(data.getShippingAddress());
        order.setNote(data.getNote());
        order.setStatus(OrderStatus.PENDING); // đơn mới luôn là PENDING

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem input : data.getItems()) {
            if (input.getProductId() == null
                    || input.getVariantId() == null
                    || input.getSize() == null
                    || input.getColor() == null
                    || input.getProductName() == null
                    || input.getUnitPrice() == null
                    || input.getQuantity() == null
                    || input.getQuantity() <= 0) {
                throw new IllegalArgumentException("Chi tiết đơn hàng không hợp lệ");
            }

            OrderItem item = new OrderItem();
            item.setProductId(input.getProductId());
            item.setVariantId(input.getVariantId());
            item.setProductName(input.getProductName());
            item.setSize(input.getSize());
            item.setColor(input.getColor());
            item.setUnitPrice(input.getUnitPrice());
            item.setQuantity(input.getQuantity());

            // BẮT BUỘC: gán đơn hàng cho chi tiết.
            // Field "order" bị @JsonIgnore nên JSON gửi lên không có giá trị này.
            item.setOrder(order);
            order.getItems().add(item);

            // total = total + unitPrice * quantity
            total = total.add(input.getUnitPrice()
                    .multiply(BigDecimal.valueOf(input.getQuantity())));
        }

        order.setTotalAmount(total); // server tự tính, không tin số client gửi
        return repository.save(order); // cascade = ALL => lưu luôn các OrderItem
    }

    /** Chỉ sửa địa chỉ và ghi chú, khi đơn còn PENDING. */
    public Order updateInfo(Long id, Order data) {
        Order order = getById(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalArgumentException("Chỉ sửa được đơn hàng đang chờ xử lý");
        }
        order.setShippingAddress(data.getShippingAddress());
        order.setNote(data.getNote());
        return repository.save(order);
    }

    /** Đổi trạng thái đơn. Đơn đã COMPLETED/CANCELLED thì không đổi được nữa. */
    public Order updateStatus(Long id, OrderStatus status) {
        Order order = getById(id);
        if (order.getStatus() == OrderStatus.COMPLETED
                || order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Đơn hàng đã kết thúc, không thể đổi trạng thái");
        }
        order.setStatus(status);
        return repository.save(order);
    }

    /** Chỉ xóa đơn đang chờ hoặc đã hủy. */
    public void delete(Long id) {
        Order order = getById(id);
        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Chỉ xóa được đơn đang chờ hoặc đã hủy");
        }
        repository.delete(order); // cascade => xóa luôn chi tiết
    }
}
