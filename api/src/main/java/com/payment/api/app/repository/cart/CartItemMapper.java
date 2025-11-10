package com.payment.api.app.repository.cart;

import com.payment.api.app.dto.response.cart.CartItemResponse;
import com.payment.api.app.entity.CartItem;

import java.util.List;

/**
 * 장바구니 아이템 Mapper
 */
public interface CartItemMapper {

    /**
     * 장바구니 ID로 아이템 목록 조회 (Entity)
     * @param cartId 장바구니 ID
     * @return 아이템 목록
     */
    List<CartItem> selectByCartId(Long cartId);

    /**
     * 장바구니 ID로 아이템 목록 조회 (Response - 상품정보 포함)
     * @param cartId 장바구니 ID
     * @return 아이템 응답 목록
     */
    List<CartItemResponse> selectByCartIdWithProduct(Long cartId);

    /**
     * 장바구니 아이템 ID로 조회
     * @param cartItemId 장바구니 아이템 ID
     * @return 아이템
     */
    CartItem selectById(Long cartItemId);

    /**
     * 장바구니와 상품으로 아이템 조회 (UNIQUE 제약 확인)
     * @param cartId 장바구니 ID
     * @param productId 상품 ID
     * @return 아이템
     */
    CartItem selectByCartIdAndProductId(Long cartId, Long productId);

    /**
     * 장바구니 아이템 생성
     * @param cartItem 아이템
     */
    void insert(CartItem cartItem);

    /**
     * 장바구니 아이템 수정
     * @param cartItem 아이템
     */
    void update(CartItem cartItem);

    /**
     * 장바구니 아이템 삭제
     * @param cartItemId 아이템 ID
     */
    void deleteById(Long cartItemId);

    /**
     * 장바구니의 모든 아이템 삭제
     * @param cartId 장바구니 ID
     */
    void deleteByCartId(Long cartId);
}
