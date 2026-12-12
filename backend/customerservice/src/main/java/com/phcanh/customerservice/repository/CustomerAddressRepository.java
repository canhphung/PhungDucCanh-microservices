package com.phcanh.customerservice.repository;

import com.phcanh.customerservice.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {

    // Mặc định đứng đầu, sau đó mới nhất trước
    List<CustomerAddress> findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(Long customerId);

    // Lọc theo cả customerId: chặn đọc/sửa địa chỉ của khách khác
    Optional<CustomerAddress> findByIdAndCustomerId(Long id, Long customerId);

    // findFirst: không ném lỗi "nhiều kết quả" nếu lỡ có 2 địa chỉ mặc định
    Optional<CustomerAddress> findFirstByCustomerIdAndIsDefaultTrueOrderByCreatedAtDesc(Long customerId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CustomerAddress a set a.isDefault = false where a.customer.id = :customerId and a.isDefault = true")
    void clearDefault(@Param("customerId") Long customerId);

    long countByCustomerId(Long customerId);
}
