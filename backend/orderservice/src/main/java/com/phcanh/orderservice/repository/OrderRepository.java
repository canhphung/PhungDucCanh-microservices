package com.phcanh.orderservice.repository;

import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.entity.PaymentMethod;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

import java.time.LocalDateTime;
import java.util.List;

// JpaSpecificationExecutor: GET /api/orders lọc nhiều điều kiện tùy chọn + phân trang ở DB
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    // Id đơn PENDING quá hạn thanh toán theo phương thức
    @Query("""
            select o.id from Order o where o.status = com.phcanh.orderservice.entity.OrderStatus.PENDING
              and ((o.paymentMethod = :wallet and o.createdAt < :walletBefore)
                or (o.paymentMethod = :bank and o.createdAt < :bankBefore))
            """)
    List<Long> findOverdue(@Param("wallet") PaymentMethod wallet, @Param("walletBefore") LocalDateTime walletBefore,
                           @Param("bank") PaymentMethod bank, @Param("bankBefore") LocalDateTime bankBefore);

    // Id đơn PENDING chưa thanh toán, chưa nhắc, sắp hết hạn thanh toán theo phương thức
    @Query("""
            select o.id from Order o where o.status = com.phcanh.orderservice.entity.OrderStatus.PENDING
              and o.paidAt is null and o.paymentRemindedAt is null
              and ((o.paymentMethod = :wallet and o.createdAt < :walletBefore)
                or (o.paymentMethod = :bank and o.createdAt < :bankBefore))
            """)
    List<Long> findPaymentReminderDue(@Param("wallet") PaymentMethod wallet, @Param("walletBefore") LocalDateTime walletBefore,
                                      @Param("bank") PaymentMethod bank, @Param("bankBefore") LocalDateTime bankBefore);

    // SELECT ... FOR UPDATE: hủy đơn và đổi trạng thái cùng lúc thì request sau chờ và đọc trạng thái mới
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(@Param("id") Long id);

    // Khách đã nhận (COMPLETED) đơn có mẫu giày này chưa (Product kiểm tra trước khi cho đánh giá)
    boolean existsByCustomerIdAndStatusAndItems_ProductId(Long customerId, OrderStatus status, Long productId);

    boolean existsByCustomerIdAndStatusAndItems_ProductIdAndItems_VariantId(Long customerId, OrderStatus status,
                                                                           Long productId, Long variantId);

    // Mốc giao thành công: đơn COMPLETED cũ (trước khi có completed_at) lấy paid_at, rồi created_at
    String DONE_AT = "coalesce(o.completedAt, o.paidAt, o.createdAt)";

    // [ngày giờ giao, total_amount - tiền đã hoàn khi trả một phần] của đơn COMPLETED trong khoảng
    @Query("select " + DONE_AT + ", o.totalAmount - coalesce((select sum(r.refundAmount) from OrderReturn r where r.order = o), 0)"
            + " from Order o"
            + " where o.status = com.phcanh.orderservice.entity.OrderStatus.COMPLETED"
            + " and " + DONE_AT + " >= :from and " + DONE_AT + " < :to")
    List<Object[]> completedRevenue(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    // [status, số đơn] theo ngày tạo
    @Query("select o.status, count(o) from Order o where o.createdAt >= :from and o.createdAt < :to group by o.status")
    List<Object[]> countByStatus(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    // [variantId, tên, size, màu, số đôi bán] của đơn COMPLETED, nhiều nhất trước. max(): tên/size chụp có thể khác nhau giữa các đơn
    @Query("select i.variantId, max(i.productName), max(i.size), max(i.color), sum(i.quantity - coalesce(i.returnedQuantity, 0))"
            + " from OrderItem i join i.order o"
            + " where o.status = com.phcanh.orderservice.entity.OrderStatus.COMPLETED"
            + " and " + DONE_AT + " >= :from and " + DONE_AT + " < :to"
            + " group by i.variantId having sum(i.quantity - coalesce(i.returnedQuantity, 0)) > 0"
            + " order by sum(i.quantity - coalesce(i.returnedQuantity, 0)) desc")
    List<Object[]> topVariants(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable page);

    // Tổng số đôi của mọi đơn đã giao (COMPLETED + RETURNED), tính cả đôi đã trả
    @Query("select coalesce(sum(i.quantity), 0) from OrderItem i join i.order o"
            + " where o.status in (com.phcanh.orderservice.entity.OrderStatus.COMPLETED, com.phcanh.orderservice.entity.OrderStatus.RETURNED)")
    long pairsSold();

    // [productId, số đôi bán] của đơn COMPLETED, nhiều nhất trước
    @Query("select i.productId, sum(i.quantity - coalesce(i.returnedQuantity, 0))"
            + " from OrderItem i join i.order o"
            + " where o.status = com.phcanh.orderservice.entity.OrderStatus.COMPLETED"
            + " group by i.productId having sum(i.quantity - coalesce(i.returnedQuantity, 0)) > 0"
            + " order by sum(i.quantity - coalesce(i.returnedQuantity, 0)) desc")
    List<Object[]> topProducts(Pageable page);
}
