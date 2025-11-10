package com.payment.api.app.dto.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.ibatis.type.Alias;

import java.io.Serializable;

/**
 * 주문 상품 응답 DTO
 */
@Alias("OrderItemResponse")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "주문 상품 ID", example = "1")
    private Long orderItemId;

    @Schema(description = "상품 ID", example = "1")
    private Long productId;

    @Schema(description = "상품명", example = "노트북")
    private String productName;

    @Schema(description = "상품 가격 (원)", example = "50000")
    private Long price;

    @Schema(description = "주문 수량", example = "2")
    private Integer quantity;

    @Schema(description = "상품 소계 (가격 × 수량)", example = "100000")
    private Long totalPrice;

    @Schema(description = "현재 재고", example = "50")
    private Integer stock;

    @Schema(description = "상품 이미지 URL", example = "https://example.com/image.jpg")
    private String imageUrl;

    @Schema(description = "상품 상태", example = "COMPLETED")
    private String itemStatus;
}
