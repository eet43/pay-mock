package com.payment.api.app.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * API 공통 Exception
 * 비즈니스 로직에서 발생하는 예외를 처리합니다.
 */
@Getter
public class ApiException extends RuntimeException {
    private final HttpStatus httpStatus;
    private final String errorCode;
    private final Object data;

    public ApiException(String message, String errorCode) {
        super(message);
        this.httpStatus = HttpStatus.BAD_REQUEST;
        this.errorCode = errorCode;
        this.data = null;
    }

    public ApiException(String message, HttpStatus httpStatus, String errorCode) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.data = null;
    }

    public ApiException(String message, HttpStatus httpStatus, String errorCode, Object data) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.data = data;
    }
}
