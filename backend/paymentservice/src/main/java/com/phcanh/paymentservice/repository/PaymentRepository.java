package com.phcanh.paymentservice.repository;

import com.phcanh.paymentservice.entity.Payment;
import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // q, from, to luôn khác null (service thay bằng "" / mốc rất xa): Postgres không đoán được kiểu tham số null
    @Query("""
            select p from Payment p
            where (:orderId is null or p.orderId = :orderId)
              and (:customerId is null or p.customerId = :customerId)
              and (:status is null or p.status = :status)
              and (:method is null or p.method = :method)
              and upper(p.transactionCode) like concat(:q, '%')
              and p.createdAt >= :from and p.createdAt < :to
            """)
    Page<Payment> search(@Param("orderId") Long orderId, @Param("customerId") Long customerId,
                         @Param("status") PaymentStatus status, @Param("method") PaymentMethod method,
                         @Param("q") String q, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                         Pageable pageable);

    boolean existsByOrderIdAndStatusIn(Long orderId, Collection<PaymentStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> lockById(@Param("id") Long id);

    // Payment đã thu tiền của đơn (để hoàn); mỗi đơn chỉ có 1 payment PAID
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from Payment p where p.orderId = :orderId
              and p.status in (com.phcanh.paymentservice.entity.PaymentStatus.PAID, com.phcanh.paymentservice.entity.PaymentStatus.REFUNDED)
            order by p.id desc
            """)
    List<Payment> lockPaidByOrderId(@Param("orderId") Long orderId);

    // Chỉ đổi trạng thái tại chỗ, không gọi Order (Order tự hủy đơn quá hạn)
    @Modifying
    @Query("""
            update Payment p set p.status = com.phcanh.paymentservice.entity.PaymentStatus.EXPIRED, p.updatedAt = :now
            where p.status = com.phcanh.paymentservice.entity.PaymentStatus.PENDING
              and p.expiresAt is not null and p.expiresAt < :now
            """)
    int expireOverdue(@Param("now") LocalDateTime now);

    // [method, số giao dịch, tổng tiền] của các giao dịch đã thu trong khoảng
    @Query("""
            select p.method, count(p), coalesce(sum(p.amount), 0) from Payment p
            where p.status in (com.phcanh.paymentservice.entity.PaymentStatus.PAID, com.phcanh.paymentservice.entity.PaymentStatus.REFUNDED)
              and p.paidAt >= :from and p.paidAt < :to
            group by p.method
            """)
    List<Object[]> paidByMethod(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
