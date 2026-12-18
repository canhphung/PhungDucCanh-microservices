package com.phcanh.customerservice.dto;

import com.phcanh.customerservice.entity.Gender;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Khách tự cập nhật thông tin cá nhân và size chân. Email, mật khẩu, trạng thái không sửa ở đây. */
public record CustomerUpdateRequest(

        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Pattern(regexp = "^$|^0\\d{9}$", message = "Số điện thoại phải gồm 10 số, bắt đầu bằng 0")
        String phone,

        Gender gender,

        @Past(message = "Ngày sinh phải trước hôm nay")
        LocalDate dateOfBirth,

        @Size(max = 10, message = "Size tối đa 10 ký tự")
        @Pattern(regexp = "^$|^\\d{2}(\\.5)?$", message = "Size dạng 40 hoặc 40.5")
        String preferredSize,

        @DecimalMin(value = "10.0", message = "Chiều dài chân từ 10 đến 35 cm")
        @DecimalMax(value = "35.0", message = "Chiều dài chân từ 10 đến 35 cm")
        @Digits(integer = 2, fraction = 1, message = "Chiều dài chân tối đa 1 chữ số thập phân")
        BigDecimal footLengthCm
) {}
