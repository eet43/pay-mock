package com.payment.api.app.dto.response.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

import org.apache.ibatis.type.Alias;

/**
 * 장바구니 응답 DTO
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Alias("CartResponse")
public class CartResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "장바구니 ID", example = "1")
    private Long cartId;

    @Schema(description = "장바구니 아이템 목록")
    private List<CartItemResponse> cartItems;

    @Schema(description = "총액", example = "3000000")
    private Long totalPrice;

    @Schema(description = "아이템 개수", example = "1")
    private Integer itemCount;
}
