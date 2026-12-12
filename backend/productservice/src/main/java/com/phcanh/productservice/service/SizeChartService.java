package com.phcanh.productservice.service;

import com.phcanh.productservice.dto.SizeChartRequest;
import com.phcanh.productservice.dto.SizeChartResponse;
import com.phcanh.productservice.entity.SizeChart;
import com.phcanh.productservice.exception.ConflictException;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.SizeChartRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SizeChartService {

    private final SizeChartRepository repository;
    private final BrandService brandService;

    public SizeChartService(SizeChartRepository repository, BrandService brandService) {
        this.repository = repository;
        this.brandService = brandService;
    }

    public List<SizeChartResponse> getByBrand(Long brandId) {
        brandService.findEntity(brandId); // thương hiệu không có => 404
        return repository.findByBrandIdOrderByVnSizeAsc(brandId).stream().map(SizeChartResponse::from).toList();
    }

    public SizeChartResponse create(Long brandId, SizeChartRequest data) {
        SizeChart chart = new SizeChart();
        chart.setBrand(brandService.findEntity(brandId));
        copyFields(chart, data);
        return SizeChartResponse.from(repository.save(chart));
    }

    public SizeChartResponse update(Long id, SizeChartRequest data) {
        SizeChart chart = findEntity(id);
        copyFields(chart, data);
        return SizeChartResponse.from(repository.save(chart));
    }

    public void delete(Long id) {
        repository.delete(findEntity(id));
    }

    private SizeChart findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dòng quy đổi size id = " + id));
    }

    private void copyFields(SizeChart target, SizeChartRequest source) {
        String vn = source.vnSize().trim();
        // Đổi sang size VN khác mà thương hiệu đã có => báo trùng
        if (!vn.equals(target.getVnSize()) && repository.existsByBrandIdAndVnSize(target.getBrand().getId(), vn)) {
            throw new ConflictException("Thương hiệu đã có size " + vn);
        }
        target.setVnSize(vn);
        target.setUsSize(source.usSize());
        target.setUkSize(source.ukSize());
        target.setEuSize(source.euSize());
        target.setFootLengthCm(source.footLengthCm());
    }
}
