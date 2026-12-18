package com.phcanh.promotionservice.service;

import com.phcanh.promotionservice.dto.VoucherRequest;
import com.phcanh.promotionservice.dto.VoucherResponse;
import com.phcanh.promotionservice.dto.VoucherStatsResponse;
import com.phcanh.promotionservice.dto.VoucherUsageResponse;
import com.phcanh.promotionservice.entity.DiscountType;
import com.phcanh.promotionservice.entity.UsageStatus;
import com.phcanh.promotionservice.entity.Voucher;
import com.phcanh.promotionservice.entity.VoucherStatus;
import com.phcanh.promotionservice.exception.BadRequestException;
import com.phcanh.promotionservice.exception.ConflictException;
import com.phcanh.promotionservice.exception.ResourceNotFoundException;
import com.phcanh.promotionservice.repository.VoucherRepository;
import com.phcanh.promotionservice.repository.VoucherUsageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Quản lý mã giảm giá cho Admin, danh sách mã đang chạy cho khách, thống kê hiệu quả. */
@Service
public class VoucherService {

    private static final Logger log = LoggerFactory.getLogger(VoucherService.class);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final VoucherRepository repository;
    private final VoucherUsageRepository usageRepository;

    public VoucherService(VoucherRepository repository, VoucherUsageRepository usageRepository) {
        this.repository = repository;
        this.usageRepository = usageRepository;
    }

    public List<VoucherResponse> search(String keyword, VoucherStatus status) {
        String k = keyword != null && !keyword.isBlank() ? keyword.trim() : null;
        LocalDateTime now = LocalDateTime.now();
        return repository.search(k, status).stream().map(v -> VoucherResponse.from(v, now)).toList();
    }

    public VoucherResponse getById(Long id) {
        return VoucherResponse.from(findEntity(id), LocalDateTime.now());
    }

    /** Mã đang chạy; có customerId thì bỏ mã khách đã dùng hết lượt. */
    public List<VoucherResponse> available(Long customerId) {
        LocalDateTime now = LocalDateTime.now();
        return repository.findRunning(now).stream()
                .filter(v -> customerId == null || usageRepository.countByVoucherIdAndCustomerIdAndStatus(
                        v.getId(), customerId, UsageStatus.APPLIED) < v.getUsageLimitPerCustomer())
                .map(v -> VoucherResponse.from(v, now))
                .toList();
    }

    @Transactional
    public VoucherResponse create(VoucherRequest data) {
        String code = normalize(data.code());
        if (repository.existsByCode(code)) throw new ConflictException("Mã giảm giá đã tồn tại");
        Voucher v = new Voucher();
        v.setCode(code);
        copy(v, data);
        Voucher saved = repository.save(v);
        log.info("Tạo mã giảm giá id={}", saved.getId());
        return VoucherResponse.from(saved, LocalDateTime.now());
    }

    /** Mã đã có lượt dùng thì chỉ sửa được tên, mô tả, đơn tối thiểu, thời hạn và số lượt. */
    @Transactional
    public VoucherResponse update(Long id, VoucherRequest data) {
        Voucher v = repository.lockById(id).orElseThrow(() -> notFound(id));
        String code = normalize(data.code());
        if (usageRepository.existsByVoucherId(id)) {
            boolean changesTerms = !v.getCode().equals(code)
                    || v.getDiscountType() != data.discountType()
                    || v.getDiscountValue().compareTo(data.discountValue()) != 0
                    || !Objects.equals(v.getBrandId(), data.brandId())
                    || !Objects.equals(v.getCategoryId(), data.categoryId());
            if (changesTerms) {
                throw new ConflictException("Mã đã được sử dụng, chỉ được sửa tên, thời hạn và số lượt");
            }
        }
        if (!v.getCode().equals(code) && repository.existsByCode(code)) {
            throw new ConflictException("Mã giảm giá đã tồn tại");
        }
        if (data.usageLimit() != null && data.usageLimit() < v.getUsedCount()) {
            throw new BadRequestException("Tổng lượt không được nhỏ hơn số lượt đã dùng (" + v.getUsedCount() + ")");
        }
        v.setCode(code);
        copy(v, data);
        log.info("Sửa mã giảm giá id={}", id);
        return VoucherResponse.from(v, LocalDateTime.now());
    }

    @Transactional
    public VoucherResponse updateStatus(Long id, VoucherStatus status) {
        Voucher v = repository.lockById(id).orElseThrow(() -> notFound(id));
        LocalDateTime now = LocalDateTime.now();
        if (status == VoucherStatus.ACTIVE && v.getStatus() == VoucherStatus.INACTIVE && now.isAfter(v.getEndAt())) {
            throw new BadRequestException("Mã đã hết hạn, hãy gia hạn trước khi bật lại");
        }
        v.setStatus(status);
        log.info("Đổi trạng thái mã giảm giá id={} status={}", id, status);
        return VoucherResponse.from(v, now);
    }

    @Transactional
    public void delete(Long id) {
        Voucher v = repository.lockById(id).orElseThrow(() -> notFound(id));
        if (v.getUsedCount() > 0 || usageRepository.existsByVoucherId(id)) {
            throw new ConflictException("Mã đã được sử dụng, không thể xóa, hãy ngừng áp dụng");
        }
        repository.delete(v);
        log.info("Xóa mã giảm giá id={}", id);
    }

    public List<VoucherUsageResponse> usages(Long id) {
        findEntity(id);
        return usageRepository.findByVoucher(id).stream().map(VoucherUsageResponse::from).toList();
    }

    /** Lọc theo ngày dùng mã: from <= used_at < to + 1 ngày. */
    public List<VoucherStatsResponse> stats(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Ngày bắt đầu phải trước ngày kết thúc");
        }
        return repository.stats(from != null ? from.atStartOfDay() : null,
                to != null ? to.plusDays(1).atStartOfDay() : null);
    }

    // ================== Hàm phụ ==================

    Voucher findEntity(Long id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    static String normalize(String code) {
        return code.trim().toUpperCase();
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Không tìm thấy mã giảm giá id = " + id);
    }

    private static void copy(Voucher v, VoucherRequest data) {
        if (!data.endAt().isAfter(data.startAt())) {
            throw new BadRequestException("Thời gian kết thúc phải sau thời gian bắt đầu");
        }
        if (data.discountType() == DiscountType.PERCENT && data.discountValue().compareTo(HUNDRED) > 0) {
            throw new BadRequestException("Phần trăm giảm phải từ 1 đến 100");
        }
        v.setName(data.name().trim());
        v.setDescription(data.description() != null && !data.description().isBlank() ? data.description().trim() : null);
        v.setDiscountType(data.discountType());
        v.setDiscountValue(data.discountValue());
        // Trần giảm chỉ có nghĩa với PERCENT
        v.setMaxDiscountAmount(data.discountType() == DiscountType.PERCENT ? data.maxDiscountAmount() : null);
        v.setMinOrderAmount(data.minOrderAmount() != null ? data.minOrderAmount() : BigDecimal.ZERO);
        v.setBrandId(data.brandId());
        v.setCategoryId(data.categoryId());
        v.setStartAt(data.startAt());
        v.setEndAt(data.endAt());
        v.setUsageLimit(data.usageLimit());
        v.setUsageLimitPerCustomer(data.usageLimitPerCustomer() != null ? data.usageLimitPerCustomer() : 1);
    }
}
