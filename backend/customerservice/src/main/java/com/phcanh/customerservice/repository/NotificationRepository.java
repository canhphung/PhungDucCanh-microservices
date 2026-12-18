package com.phcanh.customerservice.repository;

import com.phcanh.customerservice.entity.Notification;
import com.phcanh.customerservice.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByOrderIdAndType(Long orderId, NotificationType type);
}
