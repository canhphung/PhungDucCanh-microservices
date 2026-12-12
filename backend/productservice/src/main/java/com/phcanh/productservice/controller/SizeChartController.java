package com.phcanh.productservice.controller;

import com.phcanh.productservice.dto.SizeChartRequest;
import com.phcanh.productservice.dto.SizeChartResponse;
import com.phcanh.productservice.service.SizeChartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 *   GET    /api/brands/{brandId}/size-charts  => bảng quy đổi size của thương hiệu
 *   POST   /api/brands/{brandId}/size-charts  => thêm dòng quy đổi
 *   PUT    /api/size-charts/{id}              => sửa
 *   DELETE /api/size-charts/{id}              => xóa
 */
@RestController
@RequestMapping("/api")
public class SizeChartController {

    private final SizeChartService service;

    public SizeChartController(SizeChartService service) {
        this.service = service;
    }

    @GetMapping("/brands/{brandId}/size-charts")
    public List<SizeChartResponse> getByBrand(@PathVariable Long brandId) {
        return service.getByBrand(brandId);
    }

    @PostMapping("/brands/{brandId}/size-charts")
    public ResponseEntity<SizeChartResponse> create(@PathVariable Long brandId,
                                                    @Valid @RequestBody SizeChartRequest data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(brandId, data));
    }

    @PutMapping("/size-charts/{id}")
    public SizeChartResponse update(@PathVariable Long id, @Valid @RequestBody SizeChartRequest data) {
        return service.update(id, data);
    }

    @DeleteMapping("/size-charts/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
