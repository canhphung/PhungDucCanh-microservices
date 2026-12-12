package com.phcanh.customerservice.repository;

import com.phcanh.customerservice.entity.Customer;
import com.phcanh.customerservice.entity.CustomerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    /** Tìm theo tên / email / SĐT (keyword null = tất cả), lọc trạng thái (null = tất cả), mới nhất trước. */
    @Query("""
            select c from Customer c
            where (:keyword is null
                   or lower(c.fullName) like lower(concat('%', :keyword, '%'))
                   or c.email like lower(concat('%', :keyword, '%'))
                   or c.phone like concat('%', :keyword, '%'))
              and (:status is null or c.status = :status)
            order by c.createdAt desc""")
    List<Customer> search(@Param("keyword") String keyword, @Param("status") CustomerStatus status);
}
