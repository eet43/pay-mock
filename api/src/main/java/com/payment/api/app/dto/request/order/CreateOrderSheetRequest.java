package com.payment.api.app.dto.request.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 주문서 생성 요청 DTO
 * 장바구니 선택 또는 상품상세 바로주문 시 사용
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderSheetRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "장바구니 아이템 IDs (선택)", example = "[1, 2, 3]")
    private List<Long> cartItemIds;

    @Schema(description = "상품 ID (상품상세 바로주문 시)", example = "1")
    private Long productId;

    @Schema(description = "상품 수량 (상품상세 바로주문 시)", example = "2")
    private Integer quantity;
}
