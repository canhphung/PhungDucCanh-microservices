package com.phcanh.paymentservice.dto;

import jakarta.validation.constraints.Size;

/** Body không bắt buộc. note: vd mã giao dịch ngân hàng. */
public record ConfirmRequest(@Size(max = 255, message = "Ghi chú tối đa 255 ký tự") String note) {}
