package com.phcanh.inventoryservice.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Một trang dữ liệu: dạng chung cho các danh sách phân trang (frontend đọc content + totalPages). */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(Page<T> p) {
        return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
}
