package com.payment.api.app.service.cart;

import com.payment.api.app.dto.response.cart.CartResponse;

/**
 * 장바구니 서비스 인터페이스
 */
public interface CartService {

    /**
     * 장바구니 조회
     * @param memberId 회원 ID (로그인 사용자)
     * @param sessionId 세션 ID (비로그인 사용자)
     * @return 장바구니 응답
     */
    CartResponse getCart(Long memberId, String sessionId);

    /**
     * 장바구니에 아이템 추가
     * @param memberId 회원 ID
     * @param sessionId 세션 ID
     * @param productId 상품 ID
     * @param quantity 수량
     * @return 업데이트된 장바구니
     */
    CartResponse addToCart(Long memberId, String sessionId, Long productId, Integer quantity);

    /**
     * 장바구니 아이템 수량 수정
     * @param cartItemId 장바구니 아이템 ID
     * @param quantity 새 수량
     * @return 업데이트된 장바구니
     */
    CartResponse updateCartItem(Long cartItemId, Integer quantity);

    /**
     * 장바구니 아이템 삭제
     * @param cartItemId 장바구니 아이템 ID
     * @return 업데이트된 장바구니
     */
    CartResponse deleteCartItem(Long cartItemId);

    /**
     * 장바구니 비우기
     * @param memberId 회원 ID
     * @param sessionId 세션 ID
     * @return 빈 장바구니
     */
    CartResponse clearCart(Long memberId, String sessionId);
}
