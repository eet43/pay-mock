package com.payment.api.app.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.type.Alias;

/**
 * 장바구니 엔티티
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Alias("Cart")
public class Cart implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long cartId;
    private Long memberId;
    private String sessionId;
    private Long totalPrice;
    private Integer itemCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 관계: 장바구니 아이템
    private List<CartItem> cartItems;
}
