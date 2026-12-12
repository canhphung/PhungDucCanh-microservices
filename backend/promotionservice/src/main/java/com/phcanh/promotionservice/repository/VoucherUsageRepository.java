package com.phcanh.promotionservice.repository;

import com.phcanh.promotionservice.entity.UsageStatus;
import com.phcanh.promotionservice.entity.VoucherUsage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VoucherUsageRepository extends JpaRepository<VoucherUsage, Long> {

    @Query("select u from VoucherUsage u join fetch u.voucher where u.orderId = :orderId")
    Optional<VoucherUsage> findByOrderId(@Param("orderId") Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from VoucherUsage u where u.orderId = :orderId")
    Optional<VoucherUsage> lockByOrderId(@Param("orderId") Long orderId);

    // Chỉ lấy id (không nạp entity) để còn khóa voucher rồi mới đọc usage
    @Query("select u.voucher.id from VoucherUsage u where u.orderId = :orderId")
    Optional<Long> findVoucherIdByOrderId(@Param("orderId") Long orderId);

    long countByVoucherIdAndCustomerIdAndStatus(Long voucherId, Long customerId, UsageStatus status);

    boolean existsByVoucherId(Long voucherId);

    @Query("select u from VoucherUsage u join fetch u.voucher where u.voucher.id = :voucherId order by u.usedAt desc, u.id desc")
    List<VoucherUsage> findByVoucher(@Param("voucherId") Long voucherId);
}
