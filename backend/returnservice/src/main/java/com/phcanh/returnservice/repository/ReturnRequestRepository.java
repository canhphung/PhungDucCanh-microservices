package com.phcanh.returnservice.repository;

import com.phcanh.returnservice.entity.ReturnRequest;
import com.phcanh.returnservice.entity.ReturnStatus;
import com.phcanh.returnservice.entity.ReturnType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<ReturnRequest> findWithItemsById(Long id);

    // SELECT ... FOR UPDATE (không fetch join: Postgres không khóa được phía nullable của left join), items nạp lười.
    // Khách hủy / admin nhận hàng / từ chối cùng lúc thì chạy lần lượt, thao tác sau thấy trạng thái mới
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReturnRequest r where r.id = :id")
    Optional<ReturnRequest> lockById(@Param("id") Long id);

    // Khóa theo đơn tới hết transaction: 2 yêu cầu tạo cùng lúc cho một đơn phải chạy lần lượt
    @Query(value = "select cast(pg_advisory_xact_lock(:orderId) as text)", nativeQuery = true)
    String lockOrder(@Param("orderId") long orderId);

    // Không fetch join items (sẽ phân trang trong RAM); items nạp theo lô nhờ @BatchSize ở ReturnRequest
    @Query("""
            select r from ReturnRequest r
            where (:customerId is null or r.customerId = :customerId)
              and (:orderId is null or r.orderId = :orderId)
              and (:status is null or r.status = :status)
              and (:type is null or r.type = :type)
              and r.createdAt >= :from and r.createdAt < :to
            """)
    Page<ReturnRequest> search(@Param("customerId") Long customerId, @Param("orderId") Long orderId,
                               @Param("status") ReturnStatus status, @Param("type") ReturnType type,
                               @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    // [orderItemId, tổng quantity] trong các yêu cầu còn hiệu lực (chưa REJECTED/CANCELLED) của đơn
    @Query("""
            select i.orderItemId, sum(i.quantity) from ReturnItem i
            where i.returnRequest.orderId = :orderId
              and i.returnRequest.status not in (com.phcanh.returnservice.entity.ReturnStatus.REJECTED,
                                                 com.phcanh.returnservice.entity.ReturnStatus.CANCELLED)
            group by i.orderItemId
            """)
    List<Object[]> sumActiveQuantityByOrderItem(@Param("orderId") Long orderId);

    // Yêu cầu RETURN khác của đơn đã hoàn tiền (APPROVED, hoặc đã có refund nhưng còn kẹt RECEIVED do lỗi kho)
    @Query("""
            select coalesce(sum(i.quantity), 0) from ReturnItem i
            where i.returnRequest.orderId = :orderId and i.returnRequest.id <> :excludeId
              and i.returnRequest.type = com.phcanh.returnservice.entity.ReturnType.RETURN
              and (i.returnRequest.status = com.phcanh.returnservice.entity.ReturnStatus.APPROVED
                   or i.returnRequest.refundId is not null)
            """)
    long sumRefundedQuantity(@Param("orderId") Long orderId, @Param("excludeId") Long excludeId);

    @Query("""
            select coalesce(sum(r.refundAmount), 0) from ReturnRequest r
            where r.orderId = :orderId and r.id <> :excludeId
              and r.type = com.phcanh.returnservice.entity.ReturnType.RETURN
              and (r.status = com.phcanh.returnservice.entity.ReturnStatus.APPROVED or r.refundId is not null)
            """)
    BigDecimal sumRefundedAmount(@Param("orderId") Long orderId, @Param("excludeId") Long excludeId);

    // [type, status, số yêu cầu] tạo trong khoảng
    @Query("""
            select r.type, r.status, count(r) from ReturnRequest r
            where r.createdAt >= :from and r.createdAt < :to
            group by r.type, r.status
            """)
    List<Object[]> countByTypeAndStatus(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(i.quantity), 0) from ReturnItem i
            where i.returnRequest.status = com.phcanh.returnservice.entity.ReturnStatus.APPROVED
              and i.returnRequest.createdAt >= :from and i.returnRequest.createdAt < :to
            """)
    long approvedQuantity(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
