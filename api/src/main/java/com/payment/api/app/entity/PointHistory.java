package com.payment.api.app.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 적립금 이력 Entity
 */
@Alias("PointHistory")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PointHistory implements Serializable {
    private static final long serialVersionUID = 3L;

    @Schema(description = "이력 ID")
    private Long historyId;

    @Schema(description = "회원 ID")
    private Long memberId;

    @Schema(description = "적립금 금액")
    private Long amount;

    @Schema(description = "타입 (EARN, USE, REFUND)")
    private String type;

    @Schema(description = "설명")
    private String description;

    @Schema(description = "생성일시")
    private LocalDateTime createdAt;
}
