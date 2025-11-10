package com.payment.api.app.dto.request.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 주문 부분취소 요청 DTO
 * 상품별 취소 시 사용
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelOrderItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "취소할 주문 상품 IDs", example = "[1, 2]")
    private List<Long> orderItemIds;

    @Schema(description = "취소 사유 (선택)", example = "상품 불량")
    private String cancelReason;
}
