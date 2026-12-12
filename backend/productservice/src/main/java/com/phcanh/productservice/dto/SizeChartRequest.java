package com.phcanh.productservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SizeChartRequest(
        @NotBlank(message = "Size VN không được để trống")
        @Size(max = 10, message = "Size VN tối đa 10 ký tự")
        String vnSize,

        @Size(max = 10, message = "Size US tối đa 10 ký tự")
        String usSize,

        @Size(max = 10, message = "Size UK tối đa 10 ký tự")
        String ukSize,

        @Size(max = 10, message = "Size EU tối đa 10 ký tự")
        String euSize,

        @DecimalMin(value = "0.1", message = "Chiều dài chân phải lớn hơn 0")
        @DecimalMax(value = "40.0", message = "Chiều dài chân tối đa 40 cm")
        @Digits(integer = 2, fraction = 1, message = "Chiều dài chân tính bằng cm, tối đa 1 chữ số thập phân")
        BigDecimal footLengthCm
) {}
