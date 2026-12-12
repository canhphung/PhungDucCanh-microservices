package com.phcanh.customerservice.dto;

import com.phcanh.customerservice.entity.CustomerStatus;
import com.phcanh.customerservice.entity.Gender;
import com.phcanh.customerservice.entity.Role;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Không có passwordHash. */
public record CustomerResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        Gender gender,
        LocalDate dateOfBirth,
        String preferredSize,
        BigDecimal footLengthCm,
        Role role,
        CustomerStatus status,
        LocalDateTime createdAt
) {}
