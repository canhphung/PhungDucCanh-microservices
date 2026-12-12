package com.phcanh.customerservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(

        @NotBlank(message = "Tên người nhận không được để trống")
        @Size(max = 100, message = "Tên người nhận tối đa 100 ký tự")
        String receiverName,

        @NotBlank(message = "Số điện thoại người nhận không được để trống")
        @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 số, bắt đầu bằng 0")
        String receiverPhone,

        @NotBlank(message = "Địa chỉ không được để trống")
        @Size(max = 150, message = "Địa chỉ tối đa 150 ký tự")
        String addressLine,

        @NotBlank(message = "Phường/xã không được để trống")
        @Size(max = 100, message = "Phường/xã tối đa 100 ký tự")
        String ward,

        @NotBlank(message = "Quận/huyện không được để trống")
        @Size(max = 100, message = "Quận/huyện tối đa 100 ký tự")
        String district,

        @NotBlank(message = "Tỉnh/thành không được để trống")
        @Size(max = 100, message = "Tỉnh/thành tối đa 100 ký tự")
        String province,

        Boolean isDefault
) {}
