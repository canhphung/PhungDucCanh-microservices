package com.phcanh.promotionservice.service;

import com.phcanh.promotionservice.dto.VoucherLine;
import com.phcanh.promotionservice.dto.VoucherRedeemRequest;
import com.phcanh.promotionservice.dto.VoucherUsageResponse;
import com.phcanh.promotionservice.dto.VoucherValidateRequest;
import com.phcanh.promotionservice.dto.VoucherValidateResponse;
import com.phcanh.promotionservice.entity.UsageStatus;
import com.phcanh.promotionservice.entity.Voucher;
import com.phcanh.promotionservice.entity.VoucherStatus;
import com.phcanh.promotionservice.entity.VoucherUsage;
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
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Dùng mã cho đơn hàng:
 *   validate: kiểm tra + tính tiền giảm, không ghi gì (Client xem trước, Order dừng sớm)
 *   redeem  : khóa voucher, kiểm tra lại, ghi usage APPLIED, used_count + 1. Gọi lặp cùng orderId trả usage cũ
 *   release : đơn bị hủy => usage RELEASED, used_count - 1. Không có usage / đã trả thì bỏ qua
 */
@Service
public class RedemptionService {

    private static final Logger log = LoggerFactory.getLogger(RedemptionService.class);

    private final VoucherRepository voucherRepository;
    private final VoucherUsageRepository usageRepository;

    public RedemptionService(VoucherRepository voucherRepository, VoucherUsageRepository usageRepository) {
        this.voucherRepository = voucherRepository;
        this.usageRepository = usageRepository;
    }

    public VoucherValidateResponse validate(VoucherValidateRequest request) {
        Voucher v = voucherRepository.findByCode(VoucherService.normalize(request.code()))
                .orElseThrow(RedemptionService::codeNotFound);
        DiscountCalculator.Result r = check(v, request.customerId(), request.items());
        return new VoucherValidateResponse(v.getId(), v.getCode(), r.orderAmount(), r.eligibleAmount(), r.discountAmount());
    }

    // timeout 2s: xem giải thích innodb_lock_wait_timeout trong application.properties
    @Transactional(timeout = 2)
    public VoucherUsageResponse redeem(VoucherRedeemRequest request) {
        String code = VoucherService.normalize(request.code());
        // Khóa voucher TRƯỚC mọi câu đọc thường: InnoDB (REPEATABLE READ) chụp snapshot ở câu đọc thường đầu tiên,
        // khóa trước thì các câu đếm lượt bên dưới thấy cả lượt vừa commit của request chờ trước
        Voucher v = voucherRepository.lockByCode(code).orElseThrow(RedemptionService::codeNotFound);
        Optional<VoucherUsage> existing = usageRepository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            VoucherUsage u = existing.get();
            if (u.getStatus() == UsageStatus.RELEASED) {
                throw new ConflictException("Đơn hàng đã trả lại mã giảm giá, không thể dùng lại");
            }
            if (!u.getVoucher().getCode().equals(code)) {
                throw new ConflictException("Đơn hàng đã áp dụng mã giảm giá khác");
            }
            return VoucherUsageResponse.from(u);
        }

        DiscountCalculator.Result r = check(v, request.customerId(), request.items());

        VoucherUsage u = new VoucherUsage();
        u.setVoucher(v);
        u.setCustomerId(request.customerId());
        u.setOrderId(request.orderId());
        u.setOrderAmount(r.orderAmount());
        u.setDiscountAmount(r.discountAmount());
        u.setUsedAt(LocalDateTime.now());
        v.setUsedCount(v.getUsedCount() + 1);
        VoucherUsage saved = usageRepository.save(u);
        log.info("Dùng mã voucherId={} orderId={} usageId={}", v.getId(), request.orderId(), saved.getId());
        return VoucherUsageResponse.from(saved);
    }

    /**
     * Trả lượt của đơn. Khóa voucher trước (cùng thứ tự với redeem) rồi mới đọc usage bằng câu khóa,
     * nên luôn thấy số liệu mới nhất và không ghi đè used_count của request khác.
     * Có code + customerId mà đơn chưa có usage (redeem bị chậm, chưa tới): ghi sẵn một dòng RELEASED
     * để redeem đến sau bị từ chối, không giữ lượt cho đơn đã bị hủy/rollback.
     */
    @Transactional(timeout = 2)
    public void release(Long orderId, String code, Long customerId) {
        Voucher v;
        if (code != null && !code.isBlank()) {
            v = voucherRepository.lockByCode(VoucherService.normalize(code)).orElse(null);
        } else {
            v = usageRepository.findVoucherIdByOrderId(orderId).flatMap(voucherRepository::lockById).orElse(null);
        }
        if (v == null) return;
        Optional<VoucherUsage> found = usageRepository.lockByOrderId(orderId);
        if (found.isEmpty()) {
            if (code != null && customerId != null) {
                VoucherUsage tombstone = new VoucherUsage();
                tombstone.setVoucher(v);
                tombstone.setCustomerId(customerId);
                tombstone.setOrderId(orderId);
                tombstone.setOrderAmount(BigDecimal.ZERO);
                tombstone.setDiscountAmount(BigDecimal.ZERO);
                tombstone.setStatus(UsageStatus.RELEASED);
                tombstone.setUsedAt(LocalDateTime.now());
                tombstone.setReleasedAt(tombstone.getUsedAt());
                usageRepository.save(tombstone);
                log.warn("Trả mã trước khi redeem tới, ghi sẵn RELEASED orderId={} voucherId={}", orderId, v.getId());
            }
            return;
        }
        VoucherUsage u = found.get();
        if (u.getStatus() == UsageStatus.RELEASED) return;
        // code gửi lên khác mã thực tế của đơn: khóa đúng voucher của usage
        Voucher target = u.getVoucher().getId().equals(v.getId()) ? v
                : voucherRepository.lockById(u.getVoucher().getId()).orElseThrow(RedemptionService::codeNotFound);
        u.setStatus(UsageStatus.RELEASED);
        u.setReleasedAt(LocalDateTime.now());
        target.setUsedCount(target.getUsedCount() - 1);
        log.info("Trả mã voucherId={} orderId={}", target.getId(), orderId);
    }

    /** Kiểm tra điều kiện theo đúng thứ tự trong thiết kế, hợp lệ thì trả kết quả tính tiền. */
    private DiscountCalculator.Result check(Voucher v, Long customerId, List<VoucherLine> items) {
        LocalDateTime now = LocalDateTime.now();
        if (v.getStatus() == VoucherStatus.INACTIVE) throw new BadRequestException("Mã giảm giá đã ngừng áp dụng");
        if (now.isBefore(v.getStartAt())) throw new BadRequestException("Mã giảm giá chưa đến thời gian áp dụng");
        if (now.isAfter(v.getEndAt())) throw new BadRequestException("Mã giảm giá đã hết hạn");
        if (v.isExhausted()) throw new BadRequestException("Mã giảm giá đã hết lượt sử dụng");
        long used = usageRepository.countByVoucherIdAndCustomerIdAndStatus(v.getId(), customerId, UsageStatus.APPLIED);
        if (used >= v.getUsageLimitPerCustomer()) throw new BadRequestException("Bạn đã dùng hết lượt cho mã này");

        DiscountCalculator.Result r = DiscountCalculator.calculate(v, items);
        if (r.eligibleAmount().signum() == 0) {
            throw new BadRequestException("Không có sản phẩm nào trong đơn thuộc phạm vi áp dụng của mã");
        }
        if (r.eligibleAmount().compareTo(v.getMinOrderAmount()) < 0) {
            throw new BadRequestException("Đơn hàng chưa đạt giá trị tối thiểu " + money(v.getMinOrderAmount()) + "đ để dùng mã");
        }
        return r;
    }

    private static String money(BigDecimal amount) {
        return new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"))).format(amount);
    }

    private static ResourceNotFoundException codeNotFound() {
        return new ResourceNotFoundException("Mã giảm giá không tồn tại");
    }
}
