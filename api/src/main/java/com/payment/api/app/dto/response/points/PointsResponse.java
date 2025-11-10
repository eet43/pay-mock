package com.payment.api.app.dto.response.points;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 적립금 잔액 응답 DTO
 */
@Alias("PointsResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "회원 ID", example = "1")
    private Long memberId;

    @Schema(description = "적립금 잔액 (원)", example = "100000000")
    private Long balance;

    @Schema(description = "수정일시", example = "2025-10-29T10:30:00")
    private LocalDateTime updatedAt;
}
