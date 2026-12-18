package com.phcanh.productservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ImageRequest(

        @NotBlank(message = "Đường dẫn ảnh không được để trống")
        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        // Chặn javascript:... vì frontend đưa thẳng vào <img src>
        @Pattern(regexp = "^\\s*https?://.+", message = "Đường dẫn ảnh phải bắt đầu bằng http(s)://")
        String imageUrl
) {}
