package com.payment.api.app.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 주문 상품 Entity
 * order_items 테이블과 매핑
 */
@Alias("OrderItem")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "주문 상품 ID", example = "1")
    private Long orderItemId;

    @Schema(description = "주문 ID", example = "1")
    private Long orderId;

    @Schema(description = "상품 ID", example = "1")
    private Long productId;

    @Schema(description = "상품명", example = "노트북")
    private String productName;

    @Schema(description = "상품 가격 (원)", example = "50000")
    private Long price;

    @Schema(description = "주문 수량", example = "2")
    private Integer quantity;

    @Schema(description = "상품 상태", example = "COMPLETED")
    private String itemStatus;

    @Schema(description = "생성일시", example = "2025-10-27T10:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정일시", example = "2025-10-27T10:00:00")
    private LocalDateTime updatedAt;
}
