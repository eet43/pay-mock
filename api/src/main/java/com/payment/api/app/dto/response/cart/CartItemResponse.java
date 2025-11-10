package com.payment.api.app.dto.response.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

import org.apache.ibatis.type.Alias;

/**
 * 장바구니 아이템 응답 DTO
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Alias("CartItemResponse")
public class CartItemResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "장바구니 아이템 ID", example = "1")
    private Long cartItemId;

    @Schema(description = "상품 ID", example = "1")
    private Long productId;

    @Schema(description = "상품명", example = "노트북")
    private String productName;

    @Schema(description = "수량", example = "2")
    private Integer quantity;

    @Schema(description = "단가", example = "1500000")
    private Long unitPrice;

    @Schema(description = "소계 (단가 × 수량)", example = "3000000")
    private Long totalPrice;

    @Schema(description = "현재 재고", example = "10")
    private Integer stock;

    @Schema(description = "상품 이미지 URL", example = "https://example.com/notebook.jpg")
    private String imageUrl;
}
