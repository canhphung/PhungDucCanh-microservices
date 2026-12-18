package com.phcanh.inventoryservice.repository;

import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.entity.StockTransaction;
import com.phcanh.inventoryservice.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {

    // Sắp xếp theo Pageable (createdAt giảm dần); to là mốc loại trừ; không truyền null cho from/to (Postgres không đoán được kiểu)
    @Query("""
            select t from StockTransaction t
            where (:variantId is null or t.variantId = :variantId)
              and (:type is null or t.type = :type)
              and t.createdAt >= :from
              and t.createdAt < :to
            """)
    Page<StockTransaction> search(@Param("variantId") Long variantId, @Param("type") TransactionType type,
                                  @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                  Pageable pageable);

    boolean existsByTypeAndReferenceTypeAndReferenceIdAndVariantId(
            TransactionType type, ReferenceType referenceType, Long referenceId, Long variantId);
}
