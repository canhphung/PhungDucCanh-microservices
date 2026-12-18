package com.phcanh.returnservice.client;

import com.phcanh.returnservice.exception.BadGatewayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/** Gọi Payment Service: hoàn tiền cho yêu cầu trả hàng (source = RETURN). */
@Component
public class PaymentClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);

    private record RefundRequest(Long orderId, String source, Long returnRequestId, BigDecimal amount, String reason) {}

    private record RefundResponse(Long id, Long returnRequestId) {}

    private final RestClient restClient;

    public PaymentClient(RestClient.Builder builder, @Value("${services.payment.url}") String url) {
        this.restClient = builder.baseUrl(url).build();
    }

    /** Trả id refund. */
    public Long refund(Long orderId, Long returnRequestId, BigDecimal amount) {
        try {
            RefundResponse refund = restClient.post().uri("/api/refunds")
                    .body(new RefundRequest(orderId, "RETURN", returnRequestId, amount,
                            "Trả hàng, yêu cầu " + returnRequestId))
                    .retrieve().body(RefundResponse.class);
            if (refund == null) throw new BadGatewayException("Payment Service không trả về khoản hoàn tiền, vui lòng bấm duyệt lại");
            return refund.id();
        } catch (HttpClientErrorException.Conflict alreadyRefunded) {
            // Lần trước Payment đã hoàn nhưng mình bị timeout, chưa kịp lưu refund_id => tìm lại refund đó
            log.warn("Refund đã tồn tại, tìm lại refund id: returnRequestId={}, orderId={}", returnRequestId, orderId);
            List<RefundResponse> refunds = restClient.get().uri("/api/refunds?orderId={id}", orderId).retrieve()
                    .body(new ParameterizedTypeReference<List<RefundResponse>>() {});
            if (refunds == null) throw new BadGatewayException("Payment Service trả về dữ liệu rỗng");
            return refunds.stream().filter(r -> returnRequestId.equals(r.returnRequestId()))
                    .findFirst().map(RefundResponse::id)
                    .orElseThrow(() -> alreadyRefunded);
        }
    }
}
