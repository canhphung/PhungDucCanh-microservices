package com.phcanh.orderservice.repository;

import com.phcanh.orderservice.entity.Order;
import com.phcanh.orderservice.entity.OrderStatus;
import com.phcanh.orderservice.entity.PaymentMethod;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // SELECT * FROM orders WHERE customer_id = ?
    List<Order> findByCustomerId(Long customerId);

    // SELECT * FROM orders WHERE status = ?
    List<Order> findByStatus(OrderStatus status);

    // Id đơn PENDING quá hạn thanh toán theo phương thức
    @Query("""
            select o.id from Order o where o.status = com.phcanh.orderservice.entity.OrderStatus.PENDING
              and ((o.paymentMethod = :wallet and o.createdAt < :walletBefore)
                or (o.paymentMethod = :bank and o.createdAt < :bankBefore))
            """)
    List<Long> findOverdue(@Param("wallet") PaymentMethod wallet, @Param("walletBefore") LocalDateTime walletBefore,
                           @Param("bank") PaymentMethod bank, @Param("bankBefore") LocalDateTime bankBefore);

    // SELECT ... FOR UPDATE: hủy đơn và đổi trạng thái cùng lúc thì request sau chờ và đọc trạng thái mới
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(@Param("id") Long id);
}
