package com.payment.api.app.dto.request.cart;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 장바구니 아이템 수량 수정 요청 DTO
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateCartItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "수량", example = "3")
    private Integer quantity;
}
