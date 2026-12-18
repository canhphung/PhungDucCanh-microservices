package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.FitRating;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotNull(message = "customerId không được để trống")
        @Positive(message = "customerId phải lớn hơn 0")
        Long customerId, // shortcut: client tự gửi customerId, thay bằng JWT khi có đăng nhập

        @Positive(message = "variantId phải lớn hơn 0")
        Long variantId,

        @NotNull(message = "Vui lòng chấm sao")
        @Min(value = 1, message = "Số sao từ 1 đến 5")
        @Max(value = 5, message = "Số sao từ 1 đến 5")
        Integer rating,

        @NotNull(message = "Vui lòng chọn độ vừa chân")
        FitRating fit,

        @Size(max = 1000, message = "Nhận xét tối đa 1000 ký tự")
        String comment,

        @NotBlank(message = "Tên hiển thị không được để trống")
        @Size(max = 100, message = "Tên hiển thị tối đa 100 ký tự")
        String displayName
) {}
