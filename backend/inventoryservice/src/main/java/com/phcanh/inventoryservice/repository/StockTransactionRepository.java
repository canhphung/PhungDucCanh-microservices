package com.phcanh.inventoryservice.repository;

import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.entity.StockTransaction;
import com.phcanh.inventoryservice.entity.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {

    @Query("""
            select t from StockTransaction t
            where (:variantId is null or t.variantId = :variantId)
              and (:type is null or t.type = :type)
            order by t.createdAt desc, t.id desc
            """)
    List<StockTransaction> search(@Param("variantId") Long variantId, @Param("type") TransactionType type);

    boolean existsByTypeAndReferenceTypeAndReferenceIdAndVariantId(
            TransactionType type, ReferenceType referenceType, Long referenceId, Long variantId);
}
