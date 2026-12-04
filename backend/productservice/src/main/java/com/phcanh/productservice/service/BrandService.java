package com.phcanh.productservice.service;

import com.phcanh.productservice.entity.Brand;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.BrandRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BrandService {

    private final BrandRepository repository;

    public BrandService(BrandRepository repository) {
        this.repository = repository;
    }

    public List<Brand> getAll() {
        return repository.findAll();
    }

    public Brand getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy thương hiệu id = " + id));
    }

    public Brand create(Brand data) {
        if (repository.existsByName(data.getName())) {
            throw new IllegalArgumentException("Tên thương hiệu đã tồn tại");
        }
        data.setId(null);
        return repository.save(data);
    }

    public Brand update(Long id, Brand data) {
        Brand brand = getById(id);
        if (!brand.getName().equals(data.getName())
                && repository.existsByName(data.getName())) {
            throw new IllegalArgumentException("Tên thương hiệu đã tồn tại");
        }
        brand.setName(data.getName());
        brand.setDescription(data.getDescription());
        return repository.save(brand);
    }

    public void delete(Long id) {
        Brand brand = getById(id);
        repository.delete(brand);
    }
}
