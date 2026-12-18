package com.phcanh.orderservice.client;

import com.phcanh.orderservice.exception.BadGatewayException;
import com.phcanh.orderservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/**
 * Gọi Promotion Service: kiểm tra mã trước khi lưu đơn, ghi lượt dùng sau khi có orderId, trả lượt khi hủy.
 * Lỗi 4xx (mã hết hạn, chưa đạt tối thiểu...) được GlobalExceptionHandler chuyển tiếp nguyên message.
 */
@Component
public class PromotionClient {

    /** Đơn giá trong lineTotal do Order lấy từ Product, không lấy từ client. */
    public record Line(Long variantId, Long brandId, Long categoryId, BigDecimal lineTotal) {}

    public record Discount(BigDecimal orderAmount, BigDecimal discountAmount) {}

    private record ValidateRequest(String code, Long customerId, List<Line> items) {}

    private record RedeemRequest(String code, Long customerId, Long orderId, List<Line> items) {}

    private record ReleaseRequest(Long orderId, String code, Long customerId) {}

    private final RestClient restClient;

    public PromotionClient(RestClient.Builder builder, @Value("${services.promotion.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    /** Dừng sớm khi mã không dùng được; không ghi gì bên Promotion. */
    public void validate(String code, Long customerId, List<Line> items) {
        try {
            restClient.post().uri("/api/vouchers/validate")
                    .body(new ValidateRequest(code, customerId, items))
                    .retrieve().toBodilessEntity();
        } catch (ResourceAccessException | HttpServerErrorException e) {
            throw new ServiceUnavailableException("Không kiểm tra được mã giảm giá, vui lòng thử lại");
        }
    }

    /** Ghi lượt dùng cho đơn; số tiền giảm cuối cùng của đơn lấy từ đây. Gọi lại cùng orderId trả kết quả cũ. */
    public Discount redeem(String code, Long customerId, Long orderId, List<Line> items) {
        Discount discount = restClient.post().uri("/api/vouchers/redeem")
                .body(new RedeemRequest(code, customerId, orderId, items))
                .retrieve().body(Discount.class);
        if (discount == null || discount.discountAmount() == null) {
            throw new BadGatewayException("Promotion Service trả về dữ liệu rỗng");
        }
        return discount;
    }

    /**
     * Trả lượt của đơn. Không có lượt hoặc đã trả thì bên kia vẫn trả 204.
     * Gửi kèm code + customerId để Promotion chặn luôn một redeem bị chậm đến sau lệnh trả lượt.
     */
    public void release(Long orderId, String code, Long customerId) {
        restClient.post().uri("/api/vouchers/release")
                .body(new ReleaseRequest(orderId, code, customerId))
                .retrieve().toBodilessEntity();
    }
}
