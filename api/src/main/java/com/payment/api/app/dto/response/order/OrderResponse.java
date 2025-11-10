package com.payment.api.app.dto.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 주문 응답 DTO
 * 주문 상세 조회 및 목록 조회 시 사용
 */
@Alias("OrderResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "주문 ID", example = "1")
    private Long orderId;

    @Schema(description = "주문번호", example = "ORD-20251027-001")
    private String orderNumber;

    @Schema(description = "상품 총액 (원)", example = "150000")
    private Long totalAmount;

    @Schema(description = "사용한 적립금 (원)", example = "50000")
    private Long pointAmount;

    @Schema(description = "최종 결제액 (원)", example = "100000")
    private Long paymentAmount;

    @Schema(description = "주문 상태", example = "COMPLETED")
    private String orderStatus;

    @Schema(description = "주문 상품 목록")
    private List<OrderItemResponse> items;

    @Schema(description = "배송지 정보")
    private ShippingInfoResponse shippingInfo;

    @Schema(description = "생성일시", example = "2025-10-27T10:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정일시", example = "2025-10-27T10:00:00")
    private LocalDateTime updatedAt;
}
