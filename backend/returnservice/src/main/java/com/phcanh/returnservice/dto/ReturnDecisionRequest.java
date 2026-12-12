package com.phcanh.returnservice.dto;

import jakarta.validation.constraints.Size;

/** Dùng cho approve (không bắt buộc) và reject (bắt buộc adminNote). */
public record ReturnDecisionRequest(@Size(max = 500, message = "Ghi chú tối đa 500 ký tự") String adminNote) {}
