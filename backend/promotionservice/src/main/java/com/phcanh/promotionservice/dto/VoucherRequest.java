package com.phcanh.promotionservice.dto;

import com.phcanh.promotionservice.entity.DiscountType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Tạo/sửa mã. brandId/categoryId để trống = mọi thương hiệu/loại giày. */
public record VoucherRequest(
        @NotBlank(message = "Mã không được để trống") @Size(max = 30, message = "Mã tối đa 30 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã chỉ gồm chữ, số, gạch ngang, gạch dưới")
        String code,
        @NotBlank(message = "Tên chương trình không được để trống") @Size(max = 150, message = "Tên tối đa 150 ký tự")
        String name,
        @Size(max = 255, message = "Mô tả tối đa 255 ký tự") String description,
        @NotNull(message = "Chọn kiểu giảm") DiscountType discountType,
        @NotNull(message = "Nhập mức giảm") @Positive(message = "Mức giảm phải lớn hơn 0")
        @Digits(integer = 10, fraction = 2, message = "Mức giảm tối đa 10 chữ số phần nguyên, 2 chữ số thập phân") BigDecimal discountValue,
        @Positive(message = "Giảm tối đa phải lớn hơn 0")
        @Digits(integer = 10, fraction = 2, message = "Giảm tối đa tối đa 10 chữ số phần nguyên, 2 chữ số thập phân") BigDecimal maxDiscountAmount,
        @PositiveOrZero(message = "Đơn tối thiểu phải >= 0")
        @Digits(integer = 10, fraction = 2, message = "Đơn tối thiểu tối đa 10 chữ số phần nguyên, 2 chữ số thập phân") BigDecimal minOrderAmount,
        @Positive(message = "brandId phải lớn hơn 0") Long brandId,
        @Positive(message = "categoryId phải lớn hơn 0") Long categoryId,
        @NotNull(message = "Chọn thời gian bắt đầu") LocalDateTime startAt,
        @NotNull(message = "Chọn thời gian kết thúc") LocalDateTime endAt,
        @Positive(message = "Tổng lượt phải lớn hơn 0") Integer usageLimit,
        @Positive(message = "Lượt mỗi khách phải lớn hơn 0") Integer usageLimitPerCustomer
) {}
