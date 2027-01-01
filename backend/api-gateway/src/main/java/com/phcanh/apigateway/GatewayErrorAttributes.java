package com.phcanh.apigateway;

import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.webflux.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;

import java.net.ConnectException;
import java.util.Map;

/**
 * Lỗi do chính Gateway sinh ra (Service tắt, sai đường dẫn) có "message" như GlobalExceptionHandler của các Service,
 * vì Frontend hiển thị message đó. Service vừa tắt nhưng Eureka chưa kịp loại thì mặc định là 500, đổi thành 503.
 */
@Component
public class GatewayErrorAttributes extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(ServerRequest request, ErrorAttributeOptions options) {
        Map<String, Object> body = super.getErrorAttributes(request, options);
        if (getError(request) instanceof ConnectException) {
            body.put("status", 503);
            body.put("error", "Service Unavailable");
        }
        body.put("message", switch ((int) body.get("status")) {
            case 404 -> "Không tìm thấy đường dẫn";
            case 503 -> "Dịch vụ tạm thời không hoạt động, vui lòng thử lại sau";
            default -> "Có lỗi xảy ra, vui lòng thử lại sau";
        });
        return body;
    }
}
