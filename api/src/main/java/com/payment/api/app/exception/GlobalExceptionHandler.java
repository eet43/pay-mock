package com.payment.api.app.exception;

import com.payment.api.app.common.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

/**
 * 전역 예외 처리 클래스
 * 애플리케이션에서 발생하는 모든 예외를 처리합니다.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * API Exception 처리
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Response<?>> handleApiException(ApiException ex, WebRequest request) {
        log.error("ApiException occurred: {}", ex.getMessage(), ex);
        Response<?> response = Response.error(ex.getMessage(), ex.getErrorCode(), ex.getData());
        return new ResponseEntity<>(response, ex.getHttpStatus());
    }

    /**
     * 입력값 검증 예외 처리
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Response<?>> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException ex,
            WebRequest request) {
        log.error("Validation error occurred: {}", ex.getMessage(), ex);
        String message = ex.getBindingResult().getFieldError() != null ?
                ex.getBindingResult().getFieldError().getDefaultMessage() :
                "Validation failed";
        Response<?> response = Response.error(message, "VALIDATION_ERROR");
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    /**
     * 모든 예외 처리 (기본 핸들러)
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<?>> handleException(Exception ex, WebRequest request) {
        log.error("Unexpected exception occurred: {}", ex.getMessage(), ex);
        Response<?> response = Response.error("Internal Server Error", "INTERNAL_SERVER_ERROR");
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
