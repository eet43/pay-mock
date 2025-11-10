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
 * 적립금 이력 응답 DTO (단일 항목)
 */
@Alias("PointHistoryResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointHistoryResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "이력 ID", example = "1")
    private Long historyId;

    @Schema(description = "회원 ID", example = "1")
    private Long memberId;

    @Schema(description = "적립금 금액 변동 (원)", example = "-50000")
    private Long amount;

    @Schema(description = "타입", example = "USE", allowableValues = {"EARN", "USE", "REFUND"})
    private String type;

    @Schema(description = "설명", example = "ORD-20251024-001 주문 결제")
    private String description;

    @Schema(description = "생성일시", example = "2025-10-29T10:30:00")
    private LocalDateTime createdAt;
}
