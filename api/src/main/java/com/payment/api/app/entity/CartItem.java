package com.payment.api.app.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

import org.apache.ibatis.type.Alias;

/**
 * 장바구니 아이템 엔티티
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Alias("CartItem")
public class CartItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long cartItemId;
    private Long cartId;
    private Long productId;
    private Integer quantity;
    private Long unitPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
