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
 * 적립금 Entity
 */
@Alias("Points")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Points implements Serializable {
    private static final long serialVersionUID = 2L;

    @Schema(description = "적립금 ID")
    private Long pointId;

    @Schema(description = "회원 ID")
    private Long memberId;

    @Schema(description = "적립금 잔액")
    private Long balance;

    @Schema(description = "수정일시")
    private LocalDateTime updatedAt;
}
