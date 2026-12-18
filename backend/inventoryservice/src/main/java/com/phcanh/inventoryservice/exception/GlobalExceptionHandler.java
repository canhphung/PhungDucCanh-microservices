package com.phcanh.inventoryservice.exception;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Bắt lỗi chung cho tất cả Controller của Inventory Service
 * và chuyển thành JSON + HTTP Status phù hợp.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException e) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // 409 - không đủ hàng, errors: {variantId: "Size 41 màu Trắng chỉ còn 2 đôi"}
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<Map<String, Object>> handleInsufficient(InsufficientStockException e) {
        return build(HttpStatus.CONFLICT, e.getMessage(), e.getErrors());
    }

    // 409 - chờ khóa tồn kho quá lâu (nhiều đơn cùng lúc): báo khách thử lại, không giữ gì
    @ExceptionHandler({PessimisticLockingFailureException.class, QueryTimeoutException.class, TransactionTimedOutException.class})
    public ResponseEntity<Map<String, Object>> handleBusy(RuntimeException e) {
        log.warn("Chờ khóa tồn kho quá lâu: {}", e.getClass().getSimpleName());
        return build(HttpStatus.CONFLICT, "Kho đang bận, vui lòng thử lại");
    }

    // 409 - sai trạng thái (xuất hàng đã trả lại kho, giữ hàng lần 2 với danh sách khác...)
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleStateConflict(ConflictException e) {
        return build(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> errors.put(f.getField(), f.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    // 400 - @RequestParam/@PathVariable sai ràng buộc (controller có @Validated => ConstraintViolationException)
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraint(ConstraintViolationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> {
            String path = v.getPropertyPath().toString();
            errors.put(path.substring(path.lastIndexOf('.') + 1), v.getMessage());
        });
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> handleMethodValidation(HandlerMethodValidationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getParameterValidationResults().forEach(r -> r.getResolvableErrors()
                .forEach(err -> errors.put(r.getMethodParameter().getParameterName(), err.getDefaultMessage())));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(DataIntegrityViolationException e) {
        log.warn("Vi phạm ràng buộc DB: {}", e.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "Dữ liệu bị trùng hoặc đang được sử dụng");
    }

    // ===== Lỗi khi gọi Service khác bằng RestClient =====

    // 503 - Product Service chưa khởi động / không kết nối được
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, Object>> handleServiceUnavailable(ResourceAccessException e) {
        log.warn("Không kết nối được Product Service: {}", e.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Không thể kết nối đến Service phụ thuộc");
    }

    // 502 - Service khác trả body rỗng
    @ExceptionHandler(BadGatewayException.class)
    public ResponseEntity<Map<String, Object>> handleEmptyRemote(BadGatewayException e) {
        log.warn(e.getMessage());
        return build(HttpStatus.BAD_GATEWAY, e.getMessage());
    }

    // 400/404/409 từ Service khác: chuyển tiếp nguyên message (và errors) để khách đọc được,
    // vd "Không tìm thấy biến thể id = 9", "Không tìm thấy địa chỉ"
    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<Map<String, Object>> handleRemoteClientError(HttpClientErrorException e) {
        int code = e.getStatusCode().value();
        if (code != 400 && code != 404 && code != 409) {
            return handleBadGateway(e);
        }
        Map<?, ?> remote = readBody(e);
        Object message = remote != null && remote.get("message") != null
                ? remote.get("message") : "Service phụ thuộc trả về lỗi: " + code;
        return build(HttpStatus.valueOf(code), message, remote != null ? remote.get("errors") : null);
    }

    // 502 - Service khác trả về lỗi không mong đợi (4xx khác, 5xx)
    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<Map<String, Object>> handleBadGateway(RestClientResponseException e) {
        log.warn("Service phụ thuộc trả về lỗi {}", e.getStatusCode().value());
        return build(HttpStatus.BAD_GATEWAY, "Service phụ thuộc trả về lỗi: " + e.getStatusCode().value());
    }

    private Map<?, ?> readBody(RestClientResponseException e) {
        try {
            return e.getResponseBodyAs(Map.class);
        } catch (RuntimeException notJson) {
            log.warn("Body lỗi {} từ Service phụ thuộc không phải JSON", e.getStatusCode().value());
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

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParam(MissingServletRequestParameterException e) {
        return build(HttpStatus.BAD_REQUEST, "Thiếu tham số '" + e.getParameterName() + "'");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                "Phương thức " + e.getMethod() + " không được hỗ trợ cho đường dẫn này");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaType(HttpMediaTypeNotSupportedException e) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Kiểu dữ liệu gửi lên không được hỗ trợ");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResource(NoResourceFoundException e) {
        return build(HttpStatus.NOT_FOUND, "Không tìm thấy đường dẫn");
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> handleNoSuchElement(NoSuchElementException e) {
        return build(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu");
    }

    // 500 - lỗi không lường trước: không trả chi tiết cho client, ghi stack trace vào log
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception e) {
        log.error("Lỗi không mong đợi", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Hệ thống đang gặp sự cố, vui lòng thử lại sau");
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
