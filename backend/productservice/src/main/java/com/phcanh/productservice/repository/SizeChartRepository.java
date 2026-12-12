package com.phcanh.productservice.repository;

import com.phcanh.productservice.entity.SizeChart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SizeChartRepository extends JpaRepository<SizeChart, Long> {

    List<SizeChart> findByBrandIdOrderByVnSizeAsc(Long brandId);

    boolean existsByBrandIdAndVnSize(Long brandId, String vnSize);
}
