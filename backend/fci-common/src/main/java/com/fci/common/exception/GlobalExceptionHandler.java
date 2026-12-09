package com.fci.common.exception;

import com.fci.common.api.ApiResult;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResult<Void>> handleBiz(BizException e) {
        return build(e.getCode(), e.getMessage(), e.getHttpStatus());
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResult<Void>> handleBind(BindException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = fieldError == null ? ErrorCode.COMMON_400.getMessage() : fieldError.getDefaultMessage();
        return build(ErrorCode.COMMON_400, message);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResult<Void>> handleMethodValidation(HandlerMethodValidationException e) {
        return build(ErrorCode.COMMON_400, ErrorCode.COMMON_400.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResult<Void>> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .orElse(ErrorCode.COMMON_400.getMessage());
        return build(ErrorCode.COMMON_400, message);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResult<Void>> handleAccessDenied(AccessDeniedException e) {
        return build(ErrorCode.EMP_403, ErrorCode.EMP_403.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResult<Void>> handleAuthentication(AuthenticationException e) {
        return build(ErrorCode.COMMON_401, ErrorCode.COMMON_401.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResult<Void>> handleOther(Exception e) {
        log.error("unhandled exception", e);
        return build(ErrorCode.COMMON_500, ErrorCode.COMMON_500.getMessage());
    }

    private ResponseEntity<ApiResult<Void>> build(ErrorCode errorCode, String message) {
        return build(errorCode.getCode(), message, errorCode.getHttpStatus());
    }

    private ResponseEntity<ApiResult<Void>> build(String code, String message, HttpStatus httpStatus) {
        return ResponseEntity.status(httpStatus == null ? HttpStatus.OK : httpStatus)
                .body(ApiResult.fail(code, message));
    }
}