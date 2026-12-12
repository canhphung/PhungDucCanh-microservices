package com.phcanh.inventoryservice.repository;

import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.entity.StockReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {

    List<StockReservation> findByReferenceTypeAndReferenceIdOrderByVariantId(ReferenceType referenceType, Long referenceId);

    // Khóa các dòng giữ hàng khi commit/release để 2 lời gọi song song không cùng đổi trạng thái
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<StockReservation> findForUpdateByReferenceTypeAndReferenceIdOrderByVariantId(ReferenceType referenceType, Long referenceId);
}
