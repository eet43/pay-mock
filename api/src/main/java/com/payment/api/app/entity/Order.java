package com.payment.api.app.entity;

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
 * 주문 Entity
 * orders 테이블과 매핑
 */
@Alias("Order")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "주문 ID", example = "1")
    private Long orderId;

    @Schema(description = "주문번호", example = "ORD-20251027-001")
    private String orderNumber;

    @Schema(description = "회원 ID", example = "1")
    private Long memberId;

    @Schema(description = "상품 총액 (원)", example = "150000")
    private Long totalAmount;

    @Schema(description = "사용한 적립금 (원)", example = "50000")
    private Long pointAmount;

    @Schema(description = "최종 결제액 (원)", example = "100000")
    private Long paymentAmount;

    @Schema(description = "주문 상태", example = "COMPLETED")
    private String orderStatus;

    @Schema(description = "배송지 - 수령인 이름", example = "김수신")
    private String shippingName;

    @Schema(description = "배송지 - 수령인 전화번호", example = "010-9876-5432")
    private String shippingPhone;

    @Schema(description = "배송지 - 주소", example = "서울시 송파구 올림픽로")
    private String shippingAddress;

    @Schema(description = "생성일시", example = "2025-10-27T10:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정일시", example = "2025-10-27T10:00:00")
    private LocalDateTime updatedAt;

    @Schema(description = "주문 상품 목록")
    private List<OrderItem> orderItems;
}
