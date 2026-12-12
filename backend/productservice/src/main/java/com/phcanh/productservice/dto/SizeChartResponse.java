package com.phcanh.productservice.dto;

import com.phcanh.productservice.entity.SizeChart;

import java.math.BigDecimal;

public record SizeChartResponse(Long id, Long brandId, String vnSize, String usSize, String ukSize,
                                String euSize, BigDecimal footLengthCm) {

    public static SizeChartResponse from(SizeChart e) {
        return new SizeChartResponse(e.getId(), e.getBrand().getId(), e.getVnSize(), e.getUsSize(),
                e.getUkSize(), e.getEuSize(), e.getFootLengthCm());
    }
}
