package com.phcanh.customerservice.exception;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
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
 * Bắt lỗi chung cho TẤT CẢ Controller trong Service này
 * và chuyển thành JSON + HTTP Status phù hợp.
 *
 * Nhờ class này, Service chỉ cần "throw" lỗi, không cần tự trả ResponseEntity.
 * Chỉ trả nguyên message với exception của dự án; lỗi lạ rơi vào handler 500 (không lộ chi tiết).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404 - không tìm thấy
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // 400 - dữ liệu sai nghiệp vụ (quá số địa chỉ, chưa có địa chỉ giao, ...)
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException e) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // 409 - trùng email / số điện thoại, khóa tài khoản quản trị
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicate(ConflictException e) {
        return build(HttpStatus.CONFLICT, e.getMessage());
    }

    // 401 - sai email hoặc mật khẩu
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Map<String, Object>> handleUnauthorized(UnauthorizedException e) {
        return build(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    // 403 - tài khoản bị khóa
    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<Map<String, Object>> handleLocked(AccountLockedException e) {
        return build(HttpStatus.FORBIDDEN, e.getMessage());
    }

    // 400 - sai validation (@NotBlank, @NotNull, @Min, ...) khi dùng @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> errors.put(f.getField(), f.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    // 400 - sai ràng buộc trên @RequestParam / @PathVariable (controller có @Validated)
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraint(ConstraintViolationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> {
            String path = v.getPropertyPath().toString();
            errors.put(path.substring(path.lastIndexOf('.') + 1), v.getMessage()); // "search.size" -> "size"
        });
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    // 400 - như trên nhưng do Spring MVC tự kiểm tra tham số
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> handleMethodValidation(HandlerMethodValidationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getParameterValidationResults().forEach(r -> r.getResolvableErrors()
                .forEach(err -> errors.put(r.getMethodParameter().getParameterName(), err.getDefaultMessage())));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", errors);
    }

    // 409 - vi phạm ràng buộc DB (trùng unique, xóa dữ liệu đang được bảng khác tham chiếu)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(DataIntegrityViolationException e) {
        // Không log message: MariaDB ghi cả giá trị trùng (email/sđt) vào message
        log.warn("Vi phạm ràng buộc DB: {}", e.getMostSpecificCause().getClass().getSimpleName());
        return build(HttpStatus.CONFLICT, "Dữ liệu bị trùng hoặc đang được sử dụng");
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

    // 400 - thiếu @RequestParam bắt buộc (vd: PATCH /{id}/status không có ?status=)
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParam(MissingServletRequestParameterException e) {
        return build(HttpStatus.BAD_REQUEST, "Thiếu tham số '" + e.getParameterName() + "'");
    }

    // 405 - sai phương thức HTTP
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                "Phương thức " + e.getMethod() + " không được hỗ trợ cho đường dẫn này");
    }

    // 415 - Content-Type không phải JSON
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaType(HttpMediaTypeNotSupportedException e) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Kiểu dữ liệu gửi lên không được hỗ trợ");
    }

    // 404 - sai đường dẫn
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResource(NoResourceFoundException e) {
        return build(HttpStatus.NOT_FOUND, "Không tìm thấy đường dẫn");
    }

    // 404 - Optional.get() / iterator rỗng
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> handleNoSuchElement(NoSuchElementException e) {
        return build(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu");
    }

    // 500 - lỗi không lường trước (DB mất kết nối, NPE, ...): ghi stack trace, không trả chi tiết
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception e) {
        log.error("Lỗi không xử lý được", e);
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
