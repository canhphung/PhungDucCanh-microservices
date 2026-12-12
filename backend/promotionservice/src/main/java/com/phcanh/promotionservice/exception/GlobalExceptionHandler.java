package com.phcanh.promotionservice.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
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

    // 409 - trùng email / số điện thoại
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicate(IllegalStateException e) {
        return build(HttpStatus.CONFLICT, e.getMessage());
    }


    // 400 - sai validation (@NotBlank, @NotNull, @Min, ...) khi dùng @Valid
    // 409 - chờ khóa voucher quá lâu (nhiều đơn dùng cùng mã một lúc): không ghi gì, báo thử lại
    @ExceptionHandler({PessimisticLockingFailureException.class, QueryTimeoutException.class, TransactionTimedOutException.class})
    public ResponseEntity<Map<String, Object>> handleBusy(RuntimeException e) {
        return build(HttpStatus.CONFLICT, "Hệ thống đang bận, vui lòng thử lại");
    }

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
