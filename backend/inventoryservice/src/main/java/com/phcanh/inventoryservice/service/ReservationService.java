package com.phcanh.inventoryservice.service;

import com.phcanh.inventoryservice.dto.ReservationRequest;
import com.phcanh.inventoryservice.dto.ReservationResponse;
import com.phcanh.inventoryservice.entity.ReferenceType;
import com.phcanh.inventoryservice.entity.ReservationStatus;
import com.phcanh.inventoryservice.entity.Stock;
import com.phcanh.inventoryservice.entity.StockReservation;
import com.phcanh.inventoryservice.entity.TransactionType;
import com.phcanh.inventoryservice.exception.ConflictException;
import com.phcanh.inventoryservice.exception.InsufficientStockException;
import com.phcanh.inventoryservice.exception.ResourceNotFoundException;
import com.phcanh.inventoryservice.repository.StockRepository;
import com.phcanh.inventoryservice.repository.StockReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Giữ hàng cho đơn (ORDER) hoặc yêu cầu đổi size (RETURN):
 *   reserve: giữ đủ tất cả hoặc không giữ gì; gọi lặp cùng (referenceType, referenceId) không trừ 2 lần
 *   commit : RESERVED -> COMMITTED, trừ on_hand và reserved, ghi ORDER_OUT (đơn chuyển SHIPPING)
 *   release: RESERVED -> RELEASED, trả lại reserved (hủy đơn). Chưa có gì để trả thì ghi 1 dòng đánh dấu RELEASED
 *            để reserve đến muộn (bên gọi đã timeout và hủy) bị từ chối, không giữ hàng mồ côi
 */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private static final long NO_VARIANT = 0L; // variantId của dòng đánh dấu

    private final StockReservationRepository reservationRepository;
    private final StockRepository stockRepository;
    private final StockService stockService;

    public ReservationService(StockReservationRepository reservationRepository, StockRepository stockRepository,
                              StockService stockService) {
        this.reservationRepository = reservationRepository;
        this.stockRepository = stockRepository;
        this.stockService = stockService;
    }

    public ReservationResponse get(ReferenceType type, Long referenceId) {
        return ReservationResponse.from(type, referenceId, find(type, referenceId, false));
    }

    // timeout 2s: xem giải thích lock_timeout trong application.properties
    @Transactional(timeout = 2)
    public ReservationResponse reserve(ReservationRequest request) {
        ReferenceType type = request.referenceType();
        Long refId = request.referenceId();
        Map<Long, Integer> wanted = StockService.merge(request.items());

        reservationRepository.lockReference(lockKey(type, refId));
        List<StockReservation> existing = reservationRepository.findByReferenceTypeAndReferenceIdOrderByVariantId(type, refId);
        if (!existing.isEmpty()) {
            if (existing.get(0).getStatus() == ReservationStatus.RELEASED) {
                throw new ConflictException(label(type, refId) + " đã hủy giữ hàng, không giữ lại được");
            }
            Map<Long, Integer> had = new TreeMap<>();
            existing.forEach(r -> had.put(r.getVariantId(), r.getQuantity()));
            if (!had.equals(wanted)) {
                throw new ConflictException(label(type, refId) + " đã giữ hàng với danh sách khác");
            }
            return ReservationResponse.from(type, refId, existing);
        }

        // Khóa từng dòng theo thứ tự variantId, kiểm tra đủ hàng rồi mới cộng reserved
        Map<String, String> errors = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> e : wanted.entrySet()) {
            Optional<Stock> stock = stockRepository.lockById(e.getKey());
            int available = stock.map(Stock::getAvailable).orElse(0);
            if (available < e.getValue()) {
                String name = stock.map(s -> s.getProductName() + " size " + s.getSize() + " màu " + s.getColor())
                        .orElse("Biến thể id = " + e.getKey());
                errors.put(String.valueOf(e.getKey()),
                        name + (available == 0 ? " đã hết hàng" : " chỉ còn " + available + " đôi"));
            } else {
                Stock s = stock.orElseThrow(); // available >= quantity >= 1 nên chắc chắn có dòng tồn kho
                s.setReserved(s.getReserved() + e.getValue());
            }
        }
        if (!errors.isEmpty()) {
            // Ném lỗi => rollback cả những dòng đã cộng reserved ở trên
            String message = errors.size() == 1 ? errors.values().iterator().next() : "Một số size không đủ hàng";
            log.info("Không đủ hàng cho {} #{}: variant {}", type, refId, errors.keySet());
            throw new InsufficientStockException(message, errors);
        }

        List<StockReservation> lines = wanted.entrySet().stream().map(e -> {
            StockReservation r = new StockReservation();
            r.setReferenceType(type);
            r.setReferenceId(refId);
            r.setVariantId(e.getKey());
            r.setQuantity(e.getValue());
            return r;
        }).toList();
        List<StockReservation> saved = reservationRepository.saveAll(lines);
        log.info("Giữ hàng {} #{}: {} dòng", type, refId, saved.size());
        return ReservationResponse.from(type, refId, saved);
    }

    @Transactional
    public ReservationResponse commit(ReferenceType type, Long refId) {
        List<StockReservation> lines = find(type, refId, true);
        ReservationStatus status = lines.get(0).getStatus();
        if (status == ReservationStatus.COMMITTED) return ReservationResponse.from(type, refId, lines);
        if (status == ReservationStatus.RELEASED) throw new ConflictException("Hàng đã được trả lại kho, không thể xuất");

        for (StockReservation line : lines) {
            Stock stock = stockService.lock(line.getVariantId());
            stock.setOnHand(stock.getOnHand() - line.getQuantity());
            stock.setReserved(stock.getReserved() - line.getQuantity());
            stockService.record(stock, TransactionType.ORDER_OUT, line.getQuantity(), type, refId, null);
            line.setStatus(ReservationStatus.COMMITTED);
        }
        log.info("Xuất kho hàng đang giữ {} #{}: {} dòng", type, refId, lines.size());
        return ReservationResponse.from(type, refId, lines);
    }

    @Transactional
    public ReservationResponse release(ReferenceType type, Long refId) {
        reservationRepository.lockReference(lockKey(type, refId));
        if (reservationRepository.findByReferenceTypeAndReferenceIdOrderByVariantId(type, refId).isEmpty()) {
            StockReservation marker = new StockReservation();
            marker.setReferenceType(type);
            marker.setReferenceId(refId);
            marker.setVariantId(NO_VARIANT);
            marker.setQuantity(1); // CHECK quantity > 0; không tính vào stocks.reserved
            marker.setStatus(ReservationStatus.RELEASED);
            reservationRepository.save(marker);
            log.info("Trả hàng {} #{} khi chưa giữ gì: ghi đánh dấu RELEASED", type, refId);
            return ReservationResponse.from(type, refId, List.of());
        }
        List<StockReservation> lines = find(type, refId, true);
        ReservationStatus status = lines.get(0).getStatus();
        if (status == ReservationStatus.RELEASED) return ReservationResponse.from(type, refId, lines);
        if (status == ReservationStatus.COMMITTED) throw new ConflictException("Hàng đã xuất kho, hãy dùng nhập hàng hoàn");

        for (StockReservation line : lines) {
            Stock stock = stockService.lock(line.getVariantId());
            stock.setReserved(stock.getReserved() - line.getQuantity());
            line.setStatus(ReservationStatus.RELEASED);
        }
        log.info("Trả hàng đang giữ về kho {} #{}: {} dòng", type, refId, lines.size());
        return ReservationResponse.from(type, refId, lines);
    }

    private List<StockReservation> find(ReferenceType type, Long refId, boolean forUpdate) {
        List<StockReservation> lines = forUpdate
                ? reservationRepository.findForUpdateByReferenceTypeAndReferenceIdOrderByVariantId(type, refId)
                : reservationRepository.findByReferenceTypeAndReferenceIdOrderByVariantId(type, refId);
        if (lines.isEmpty()) {
            throw new ResourceNotFoundException("Không có hàng đang giữ cho " + type + " " + refId);
        }
        return lines;
    }

    // Trùng khóa giữa 2 tham chiếu khác nhau chỉ làm chờ nhau một chút, không sai dữ liệu
    static long lockKey(ReferenceType type, Long refId) {
        return refId * ReferenceType.values().length + type.ordinal();
    }

    private static String label(ReferenceType type, Long refId) {
        return (type == ReferenceType.ORDER ? "Đơn " : "Yêu cầu đổi/trả ") + refId;
    }
}
