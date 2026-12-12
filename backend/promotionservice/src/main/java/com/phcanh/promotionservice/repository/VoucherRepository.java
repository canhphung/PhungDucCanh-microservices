package com.phcanh.promotionservice.repository;

import com.phcanh.promotionservice.dto.VoucherStatsResponse;
import com.phcanh.promotionservice.entity.Voucher;
import com.phcanh.promotionservice.entity.VoucherStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    Optional<Voucher> findByCode(String code);

    boolean existsByCode(String code);

    // SELECT ... FOR UPDATE: 2 đơn dùng cùng mã lúc còn 1 lượt thì đơn sau chờ rồi thấy hết lượt
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where v.code = :code")
    Optional<Voucher> lockByCode(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where v.id = :id")
    Optional<Voucher> lockById(@Param("id") Long id);

    @Query("""
            select v from Voucher v
            where (:status is null or v.status = :status)
              and (:keyword is null or lower(v.code) like lower(concat('%', :keyword, '%'))
                   or lower(v.name) like lower(concat('%', :keyword, '%')))
            order by v.createdAt desc, v.id desc
            """)
    List<Voucher> search(@Param("keyword") String keyword, @Param("status") VoucherStatus status);

    // Mã đang chạy: ACTIVE, trong hạn, còn lượt
    @Query("""
            select v from Voucher v
            where v.status = com.phcanh.promotionservice.entity.VoucherStatus.ACTIVE
              and v.startAt <= :now and v.endAt >= :now
              and (v.usageLimit is null or v.usedCount < v.usageLimit)
            order by v.endAt
            """)
    List<Voucher> findRunning(@Param("now") LocalDateTime now);

    // Hiệu quả từng mã, kể cả mã chưa ai dùng; from/to lọc theo used_at
    @Query("""
            select new com.phcanh.promotionservice.dto.VoucherStatsResponse(
                v.id, v.code, v.name, v.usageLimit,
                coalesce(sum(case when u.status = com.phcanh.promotionservice.entity.UsageStatus.APPLIED then 1 else 0 end), 0),
                coalesce(sum(case when u.status = com.phcanh.promotionservice.entity.UsageStatus.RELEASED then 1 else 0 end), 0),
                coalesce(sum(case when u.status = com.phcanh.promotionservice.entity.UsageStatus.APPLIED then u.discountAmount else 0 end), 0),
                coalesce(sum(case when u.status = com.phcanh.promotionservice.entity.UsageStatus.APPLIED then u.orderAmount else 0 end), 0))
            from Voucher v left join VoucherUsage u on u.voucher = v
                and (:from is null or u.usedAt >= :from) and (:to is null or u.usedAt < :to)
            group by v.id, v.code, v.name, v.usageLimit
            order by v.id
            """)
    List<VoucherStatsResponse> stats(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
