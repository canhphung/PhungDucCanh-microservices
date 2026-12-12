package com.phcanh.promotionservice.config;

import com.phcanh.promotionservice.entity.DiscountType;
import com.phcanh.promotionservice.entity.Voucher;
import com.phcanh.promotionservice.repository.VoucherRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Mã mẫu để thử khi bảng còn trống: toàn shop theo %, giảm tiền cố định, và mã riêng thương hiệu Nike (brandId 1). */
@Component
public class DataSeeder implements CommandLineRunner {

    private final VoucherRepository repository;

    public DataSeeder(VoucherRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;
        LocalDateTime start = LocalDate.now().minusDays(1).atStartOfDay();
        LocalDateTime end = LocalDate.now().plusMonths(3).atStartOfDay();
        repository.save(voucher("CHAOMUNG10", "Chào mừng khách mới", "Giảm 10% tối đa 200.000đ",
                DiscountType.PERCENT, 10, 200_000L, 0, null, start, end, null));
        repository.save(voucher("GIAM300K", "Giảm 300.000đ đơn từ 3 triệu", null,
                DiscountType.FIXED, 300_000, null, 3_000_000, null, start, end, 100));
        repository.save(voucher("NIKE15", "Tuần lễ Nike", "Giảm 15% cho giày Nike, tối đa 500.000đ",
                DiscountType.PERCENT, 15, 500_000L, 0, 1L, start, end, 50));
    }

    private static Voucher voucher(String code, String name, String description, DiscountType type, long value,
                                   Long max, long min, Long brandId, LocalDateTime start, LocalDateTime end, Integer limit) {
        Voucher v = new Voucher();
        v.setCode(code);
        v.setName(name);
        v.setDescription(description);
        v.setDiscountType(type);
        v.setDiscountValue(BigDecimal.valueOf(value));
        v.setMaxDiscountAmount(max != null ? BigDecimal.valueOf(max) : null);
        v.setMinOrderAmount(BigDecimal.valueOf(min));
        v.setBrandId(brandId);
        v.setStartAt(start);
        v.setEndAt(end);
        v.setUsageLimit(limit);
        return v;
    }
}
