package com.phcanh.paymentservice.repository;

import com.phcanh.paymentservice.entity.Refund;
import com.phcanh.paymentservice.entity.RefundSource;
import com.phcanh.paymentservice.entity.RefundStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    @Query("select r from Refund r join fetch r.payment where r.orderId = :orderId and r.source = :source")
    Optional<Refund> findByOrderIdAndSource(@Param("orderId") Long orderId, @Param("source") RefundSource source);

    boolean existsByReturnRequestIdAndSource(Long returnRequestId, RefundSource source);

    boolean existsByPaymentIdAndStatus(Long paymentId, RefundStatus status);

    @Query("select r from Refund r join fetch r.payment where r.payment.id in :paymentIds order by r.id")
    List<Refund> findByPaymentIds(@Param("paymentIds") Collection<Long> paymentIds);

    @Query("""
            select r from Refund r join fetch r.payment p
            where (:orderId is null or r.orderId = :orderId)
              and (:customerId is null or p.customerId = :customerId)
              and (:status is null or r.status = :status)
            order by r.createdAt desc, r.id desc
            """)
    List<Refund> search(@Param("orderId") Long orderId, @Param("customerId") Long customerId,
                        @Param("status") RefundStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Refund r where r.id = :id")
    Optional<Refund> lockById(@Param("id") Long id);

    // [method, tổng tiền hoàn] của các yêu cầu hoàn tạo trong khoảng
    @Query("""
            select r.payment.method, coalesce(sum(r.amount), 0) from Refund r
            where r.createdAt >= :from and r.createdAt < :to
            group by r.payment.method
            """)
    List<Object[]> refundedByMethod(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
