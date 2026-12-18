package com.phcanh.returnservice.dto;

import com.phcanh.returnservice.entity.ReturnType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** customerId tạm nhận qua body, sau này lấy từ JWT. */
public record ReturnCreateRequest(
        @NotNull(message = "customerId là bắt buộc") @Positive(message = "customerId không hợp lệ") Long customerId,
        @NotNull(message = "orderId là bắt buộc") @Positive(message = "orderId không hợp lệ") Long orderId,
        @NotNull(message = "Loại yêu cầu là bắt buộc") ReturnType type,
        @NotBlank(message = "Vui lòng nhập lý do") @Size(max = 500, message = "Lý do tối đa 500 ký tự") String reason,
        @NotEmpty(message = "Phải chọn ít nhất 1 sản phẩm") @Size(max = 100, message = "Tối đa 100 sản phẩm mỗi yêu cầu")
        List<@NotNull @Valid Item> items
) {
    public record Item(
            @NotNull(message = "orderItemId là bắt buộc") @Positive(message = "orderItemId không hợp lệ") Long orderItemId,
            @NotNull(message = "Số lượng là bắt buộc") @Min(value = 1, message = "Số lượng phải lớn hơn 0") Integer quantity,
            @Positive(message = "newVariantId không hợp lệ") Long newVariantId // bắt buộc khi type = EXCHANGE
    ) {}
}
