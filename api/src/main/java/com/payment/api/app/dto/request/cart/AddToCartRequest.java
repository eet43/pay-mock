package com.payment.api.app.dto.request.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 장바구니 추가 요청 DTO
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddToCartRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "상품 ID", example = "1")
    private Long productId;

    @Schema(description = "수량", example = "2")
    private Integer quantity;
}
