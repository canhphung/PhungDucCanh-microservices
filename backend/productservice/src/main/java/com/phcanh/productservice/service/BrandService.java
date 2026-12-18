package com.phcanh.productservice.service;

import com.phcanh.productservice.dto.BrandRequest;
import com.phcanh.productservice.dto.BrandResponse;
import com.phcanh.productservice.entity.Brand;
import com.phcanh.productservice.exception.ConflictException;
import com.phcanh.productservice.exception.ResourceNotFoundException;
import com.phcanh.productservice.repository.BrandRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Tầng Service: chứa logic nghiệp vụ (kiểm tra dữ liệu, báo lỗi),
 * gọi Repository để đọc/ghi DB. Controller KHÔNG gọi Repository trực tiếp.
 */
@Service
public class BrandService {

    private static final Logger log = LoggerFactory.getLogger(BrandService.class);

    private final BrandRepository repository;

    public BrandService(BrandRepository repository) {
        this.repository = repository;
    }

    public List<BrandResponse> getAll() {
        return repository.findAll().stream().map(BrandResponse::from).toList();
    }

    public BrandResponse getById(Long id) {
        return BrandResponse.from(findEntity(id));
    }

    /** Lấy Entity để dùng nội bộ (ProductService gán brand cho mẫu giày). Không có => 404. */
    public Brand findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy thương hiệu id = " + id));
    }

    public BrandResponse create(BrandRequest data) {
        String name = data.name().trim();
        if (repository.existsByName(name)) {
            throw new ConflictException("Tên thương hiệu đã tồn tại");
        }
        Brand brand = new Brand();
        brand.setName(name);
        brand.setDescription(data.description());
        BrandResponse saved = BrandResponse.from(repository.save(brand));
        log.info("Tạo thương hiệu id={}", saved.id());
        return saved;
    }

    public BrandResponse update(Long id, BrandRequest data) {
        Brand brand = findEntity(id);
        String name = data.name().trim();
        // Đổi sang tên khác mà tên đó đã có => báo lỗi (so không phân biệt hoa thường như collation của MariaDB)
        if (!brand.getName().equalsIgnoreCase(name) && repository.existsByName(name)) {
            throw new ConflictException("Tên thương hiệu đã tồn tại");
        }
        brand.setName(name);
        brand.setDescription(data.description());
        return BrandResponse.from(repository.save(brand));
    }

    // Còn mẫu giày tham chiếu => DB báo lỗi, GlobalExceptionHandler trả 409
    public void delete(Long id) {
        repository.delete(findEntity(id));
        log.info("Xóa thương hiệu id={}", id);
    }
}
