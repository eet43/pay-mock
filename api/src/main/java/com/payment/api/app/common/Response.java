package com.payment.api.app.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * API 응답 DTO
 * 모든 API 응답은 이 객체로 감싸서 반환합니다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Response<T> {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Schema(description = "응답 타임스탬프", example = "2025-10-27 14:30:00")
    private String timestamp;

    @Schema(description = "응답 코드", example = "0000")
    private String code;

    @Schema(description = "응답 메시지", example = "성공")
    private String message;

    @Schema(description = "응답 데이터")
    private T payload;

    /**
     * 성공 응답
     *
     * @param message 응답 메시지
     * @param payload 응답 데이터
     * @return Response 객체
     */
    public static <T> Response<T> success(String message, T payload) {
        return Response.<T>builder()
                .timestamp(LocalDateTime.now().format(DATE_FORMATTER))
                .code("0000")
                .message(message)
                .payload(payload)
                .build();
    }

    /**
     * 성공 응답 (메시지 없음)
     *
     * @param payload 응답 데이터
     * @return Response 객체
     */
    public static <T> Response<T> success(T payload) {
        return success("성공", payload);
    }

    /**
     * 에러 응답
     *
     * @param message 에러 메시지
     * @param code    에러 코드
     * @return Response 객체
     */
    public static <T> Response<T> error(String message, String code) {
        return Response.<T>builder()
                .timestamp(LocalDateTime.now().format(DATE_FORMATTER))
                .code(code)
                .message(message)
                .payload(null)
                .build();
    }

    /**
     * 에러 응답 (추가 데이터 포함)
     *
     * @param message 에러 메시지
     * @param code    에러 코드
     * @param data    추가 데이터
     * @return Response 객체
     */
    public static <T> Response<T> error(String message, String code, T data) {
        return Response.<T>builder()
                .timestamp(LocalDateTime.now().format(DATE_FORMATTER))
                .code(code)
                .message(message)
                .payload(data)
                .build();
    }

    /**
     * 에러 응답 (코드 없음)
     *
     * @param message 에러 메시지
     * @return Response 객체
     */
    public static <T> Response<T> error(String message) {
        return error(message, "9999");
    }
}
