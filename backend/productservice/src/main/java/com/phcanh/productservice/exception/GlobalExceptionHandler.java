package com.phcanh.productservice.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bắt lỗi chung cho TẤT CẢ Controller trong Service này
 * và chuyển thành JSON + HTTP Status phù hợp.
 *
 * Nhờ class này, Service chỉ cần "throw" lỗi, không cần tự trả ResponseEntity.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 404 - không tìm thấy
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // 400 - dữ liệu sai nghiệp vụ (trùng tên, số lượng âm, ...)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException e) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // 400 - sai validation (@NotBlank, @NotNull, @Min, ...) khi dùng @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> errors.put(f.getField(), f.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    // 409 - vi phạm ràng buộc DB (trùng unique, xóa dữ liệu đang được bảng khác tham chiếu)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(DataIntegrityViolationException e) {
        return build(HttpStatus.CONFLICT, "Dữ liệu bị trùng hoặc đang được sử dụng");
    }

    // 409 - trùng theo quy tắc nghiệp vụ (đã đánh giá mẫu này, thương hiệu đã có size này)
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessConflict(ConflictException e) {
        return build(HttpStatus.CONFLICT, e.getMessage());
    }

    // ===== Lỗi khi gọi Order Service bằng RestClient =====

    // 503 - Order chưa khởi động / không kết nối được / quá 3s
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, Object>> handleServiceUnavailable(ResourceAccessException e) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Không thể kết nối đến Service phụ thuộc");
    }

    // 400/404/409 từ Order: chuyển tiếp nguyên message để khách đọc được
    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<Map<String, Object>> handleRemoteClientError(HttpClientErrorException e) {
        int code = e.getStatusCode().value();
        if (code != 400 && code != 404 && code != 409) {
            return handleBadGateway(e);
        }
        Map<?, ?> remote = readBody(e);
        Object message = remote != null && remote.get("message") != null
                ? remote.get("message") : "Service phụ thuộc trả về lỗi: " + code;
        return build(HttpStatus.valueOf(code), message);
    }

    // 502 - Order trả về lỗi không mong đợi (4xx khác, 5xx)
    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<Map<String, Object>> handleBadGateway(RestClientResponseException e) {
        return build(HttpStatus.BAD_GATEWAY, "Service phụ thuộc trả về lỗi: " + e.getStatusCode().value());
    }

    private Map<?, ?> readBody(RestClientResponseException e) {
        try {
            return e.getResponseBodyAs(Map.class);
        } catch (RuntimeException notJson) {
            return null; // body rỗng hoặc không phải JSON
        }
    }

    // 400 - body không phải JSON hợp lệ (thiếu dấu, sai kiểu dữ liệu, enum sai...)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException e) {
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên không đúng định dạng");
    }

    // 400 - tham số trên URL sai kiểu (vd: /api/.../abc thay vì số)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return build(HttpStatus.BAD_REQUEST, "Tham số '" + e.getName() + "' không hợp lệ");
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, Object message) {
        return build(status, message, null);
    }

    // errors = null thì không thêm field errors vào body
    private ResponseEntity<Map<String, Object>> build(HttpStatus status, Object message, Object errors) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("message", message);
        if (errors != null) body.put("errors", errors);
        return ResponseEntity.status(status).body(body);
    }
}
