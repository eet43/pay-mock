package com.payment.api.app.dto.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.util.List;

/**
 * 주문서 응답 DTO
 * 주문서 조회 시 사용 (DB 저장 X, 메모리에만 임시 저장)
 */
@Alias("OrderSheetResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSheetResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "장바구니 ID (선택사항)", example = "null")
    private Long cartId;

    @Schema(description = "주문 상품 목록")
    private List<OrderItemResponse> items;

    @Schema(description = "상품 총액 (원)", example = "150000")
    private Long totalAmount;

    @Schema(description = "사용 가능한 적립금 (원)", example = "100000000")
    private Long availablePoints;

    @Schema(description = "주문자 정보")
    private MemberInfoResponse memberInfo;
}
