package com.fci.common.exception;

import org.springframework.http.HttpStatus;

public class BizException extends RuntimeException {

    private final String code;
    private final HttpStatus httpStatus;

    public BizException(ErrorCode errorCode) {
        this(errorCode.getCode(), errorCode.getMessage(), errorCode.getHttpStatus());
    }

    public BizException(ErrorCode errorCode, String message) {
        this(errorCode.getCode(), message, errorCode.getHttpStatus());
    }

    public BizException(String code, String message) {
        this(code, message, null);
    }

    public BizException(String code, String message, HttpStatus httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    /**
     * null 表示 HTTP 200。
     */
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}