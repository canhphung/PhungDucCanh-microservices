package com.phcanh.inventoryservice.repository;

import com.phcanh.inventoryservice.entity.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {

    // SELECT ... FOR UPDATE: khóa dòng tồn kho tới hết transaction, 2 đơn đặt cùng lúc không bán vượt tồn
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.variantId = :variantId")
    Optional<Stock> lockById(@Param("variantId") Long variantId);
}
